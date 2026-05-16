package com.example.calorietracker;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class FirebaseSyncManager {

    private static final String USERS_COLLECTION = "users";
    private static final String FOOD_LOGS_COLLECTION = "foodLogs";

    private FirebaseSyncManager() {
    }

    public interface CompletionCallback {
        void onSuccess();

        void onError(String message);
    }

    public interface UserCallback {
        void onSuccess(UserAccount userAccount);

        void onError(String message);
    }

    public static boolean isSignedIn() {
        return FirebaseAuth.getInstance().getCurrentUser() != null;
    }

    public static void signOut(Context context) {
        FirebaseAuth.getInstance().signOut();
        AppPreferences.logout(context);
    }

    public static void registerUser(Context context, UserAccount userAccount, UserCallback callback) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String usernameLower = userAccount.getUsername() == null
                ? ""
                : userAccount.getUsername().trim().toLowerCase(Locale.US);

        db.collection(USERS_COLLECTION)
                .whereEqualTo("username_lower", usernameLower)
                .limit(1)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (!querySnapshot.isEmpty()) {
                        callback.onError("Username already exists");
                        return;
                    }

                    FirebaseAuth.getInstance()
                            .createUserWithEmailAndPassword(userAccount.getEmail(), userAccount.getPassword())
                            .addOnSuccessListener(authResult -> saveUserProfile(context, userAccount, callback))
                            .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not create account")));
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not verify username")));
    }

    public static void loginUser(Context context, String email, String password, UserCallback callback) {
        FirebaseAuth.getInstance()
                .signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult ->
                        refreshCurrentUserCache(context, new CompletionCallback() {
                            @Override
                            public void onSuccess() {
                                UserAccount cachedUser = AppPreferences.getCurrentUser(context);
                                if (cachedUser != null) {
                                    callback.onSuccess(cachedUser);
                                } else {
                                    callback.onError("Login succeeded, but profile data could not be loaded");
                                }
                            }

                            @Override
                            public void onError(String message) {
                                callback.onError(message);
                            }
                        }))
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Login failed")));
    }

    public static void refreshCurrentUserCache(Context context, CompletionCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null) {
            callback.onError("No signed-in Firebase user");
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    UserAccount userAccount = buildUserFromDocument(documentSnapshot, firebaseUser);
                    if (userAccount == null) {
                        callback.onError("User profile was not found in Firestore");
                        return;
                    }

                    AppPreferences.cacheCurrentUser(context, userAccount);
                    fetchFoodLogs(context, callback);
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not load profile")));
    }

    public static void updateCalorieGoal(Context context, int calorieGoal, CompletionCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        UserAccount currentUser = AppPreferences.getCurrentUser(context);
        if (firebaseUser == null || currentUser == null) {
            callback.onError("Sign in again to update the calorie goal");
            return;
        }

        FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .update("calorieGoal", calorieGoal)
                .addOnSuccessListener(unused -> {
                    AppPreferences.updateCalorieGoal(context, calorieGoal);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not update calorie goal")));
    }

    public static void updateHealthProfile(Context context, String gender, double weightKg, CompletionCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        UserAccount currentUser = AppPreferences.getCurrentUser(context);
        if (firebaseUser == null || currentUser == null) {
            callback.onError("Sign in again to update the profile");
            return;
        }

        FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .update("gender", gender, "weightKg", weightKg)
                .addOnSuccessListener(unused -> {
                    AppPreferences.updateHealthProfile(context, gender, weightKg);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not update the profile")));
    }

    public static void addFoodLog(Context context, FoodLog foodLog, CompletionCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null) {
            callback.onError("Sign in again to save food logs");
            return;
        }

        FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .collection(FOOD_LOGS_COLLECTION)
                .add(foodLog.toFirestoreMap())
                .addOnSuccessListener(documentReference -> {
                    AppPreferences.addFoodLog(context, foodLog);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not save the food log")));
    }

    public static void clearFoodLogs(Context context, CompletionCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null) {
            callback.onError("Sign in again to clear food logs");
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .collection(FOOD_LOGS_COLLECTION)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        AppPreferences.clearFoodLogs(context);
                        callback.onSuccess();
                        return;
                    }

                    WriteBatch batch = db.batch();
                    for (QueryDocumentSnapshot snapshot : querySnapshot) {
                        batch.delete(snapshot.getReference());
                    }
                    batch.commit()
                            .addOnSuccessListener(unused -> {
                                AppPreferences.clearFoodLogs(context);
                                callback.onSuccess();
                            })
                            .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not clear food logs")));
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not clear food logs")));
    }

    private static void saveUserProfile(Context context, UserAccount userAccount, UserCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null) {
            callback.onError("Account was created, but the Firebase session was lost");
            return;
        }

        FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .set(userAccount.toFirestoreMap())
                .addOnSuccessListener(unused -> {
                    AppPreferences.cacheCurrentUser(context, userAccount.withPassword(""));
                    AppPreferences.replaceFoodLogs(context, new ArrayList<>());
                    callback.onSuccess(userAccount.withPassword(""));
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not save profile data")));
    }

    private static void fetchFoodLogs(Context context, CompletionCallback callback) {
        FirebaseUser firebaseUser = FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser == null) {
            callback.onError("No signed-in Firebase user");
            return;
        }

        FirebaseFirestore.getInstance()
                .collection(USERS_COLLECTION)
                .document(firebaseUser.getUid())
                .collection(FOOD_LOGS_COLLECTION)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<FoodLog> foodLogs = new ArrayList<>();
                    for (QueryDocumentSnapshot snapshot : querySnapshot) {
                        FoodLog foodLog = FoodLog.fromFirestoreMap(snapshot.getData());
                        if (foodLog != null) {
                            foodLogs.add(foodLog);
                        }
                    }
                    foodLogs.sort(Comparator.comparingLong(FoodLog::getTimestamp));
                    AppPreferences.replaceFoodLogs(context, foodLogs);
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(readableMessage(e, "Could not load food logs")));
    }

    private static UserAccount buildUserFromDocument(DocumentSnapshot documentSnapshot, FirebaseUser firebaseUser) {
        Map<String, Object> data = documentSnapshot.getData();
        if (data == null) {
            return null;
        }
        UserAccount userAccount = UserAccount.fromFirestoreMap(data);
        if (userAccount == null) {
            return null;
        }

        if (TextUtils.isEmpty(userAccount.getEmail()) && firebaseUser.getEmail() != null) {
            return new UserAccount(
                    userAccount.getName(),
                    userAccount.getAge(),
                    userAccount.getDob(),
                    userAccount.getNationality(),
                    userAccount.getGender(),
                    userAccount.getWeightKg(),
                    userAccount.getUsername(),
                    firebaseUser.getEmail(),
                    "",
                    userAccount.getCalorieGoal()
            );
        }
        return userAccount;
    }

    @NonNull
    private static String readableMessage(Exception exception, String fallback) {
        if (exception == null || TextUtils.isEmpty(exception.getMessage())) {
            return fallback;
        }
        return exception.getMessage();
    }
}
