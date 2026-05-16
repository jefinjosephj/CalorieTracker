package com.example.calorietracker;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AppPreferences {

    private static final String PREFS_NAME = "calorie_tracker_prefs";
    private static final String KEY_USERS = "users";
    private static final String KEY_CURRENT_USER_EMAIL = "current_user_email";
    private static final String KEY_THEME_MODE = "theme_mode";

    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";

    private AppPreferences() {
    }

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean registerUser(Context context, UserAccount userAccount) {
        List<UserAccount> users = getUsers(context);
        for (UserAccount existingUser : users) {
            if (existingUser.getEmail().equalsIgnoreCase(userAccount.getEmail())
                    || existingUser.getUsername().equalsIgnoreCase(userAccount.getUsername())) {
                return false;
            }
        }
        users.add(userAccount);
        saveUsers(context, users);
        setCurrentUserEmail(context, userAccount.getEmail());
        return true;
    }

    public static UserAccount authenticateUser(Context context, String email, String password) {
        for (UserAccount userAccount : getUsers(context)) {
            if (userAccount.getEmail().equalsIgnoreCase(email)
                    && userAccount.getPassword().equals(password)) {
                setCurrentUserEmail(context, userAccount.getEmail());
                return userAccount;
            }
        }
        return null;
    }

    public static boolean isLoggedIn(Context context) {
        return getCurrentUser(context) != null;
    }

    public static UserAccount getCurrentUser(Context context) {
        String currentUserEmail = getPrefs(context).getString(KEY_CURRENT_USER_EMAIL, null);
        if (currentUserEmail == null || currentUserEmail.trim().isEmpty()) {
            return null;
        }

        for (UserAccount userAccount : getUsers(context)) {
            if (userAccount.getEmail().equalsIgnoreCase(currentUserEmail)) {
                return userAccount;
            }
        }
        return null;
    }

    public static void logout(Context context) {
        getPrefs(context).edit().remove(KEY_CURRENT_USER_EMAIL).apply();
    }

    public static void setThemeMode(Context context, String themeMode) {
        getPrefs(context).edit().putString(KEY_THEME_MODE, themeMode).apply();
    }

    public static String getThemeMode(Context context) {
        return getPrefs(context).getString(KEY_THEME_MODE, THEME_LIGHT);
    }

    public static void updateCalorieGoal(Context context, int calorieGoal) {
        UserAccount currentUser = getCurrentUser(context);
        if (currentUser == null) {
            return;
        }

        List<UserAccount> users = getUsers(context);
        for (int i = 0; i < users.size(); i++) {
            UserAccount userAccount = users.get(i);
            if (userAccount.getEmail().equalsIgnoreCase(currentUser.getEmail())) {
                users.set(i, new UserAccount(
                        userAccount.getName(),
                        userAccount.getAge(),
                        userAccount.getDob(),
                        userAccount.getNationality(),
                        userAccount.getGender(),
                        userAccount.getWeightKg(),
                        userAccount.getUsername(),
                        userAccount.getEmail(),
                        userAccount.getPassword(),
                        calorieGoal
                ));
                break;
            }
        }
        saveUsers(context, users);
    }

    public static void updateHealthProfile(Context context, String gender, double weightKg) {
        UserAccount currentUser = getCurrentUser(context);
        if (currentUser == null) {
            return;
        }

        List<UserAccount> users = getUsers(context);
        for (int i = 0; i < users.size(); i++) {
            UserAccount userAccount = users.get(i);
            if (userAccount.getEmail().equalsIgnoreCase(currentUser.getEmail())) {
                users.set(i, new UserAccount(
                        userAccount.getName(),
                        userAccount.getAge(),
                        userAccount.getDob(),
                        userAccount.getNationality(),
                        gender,
                        weightKg,
                        userAccount.getUsername(),
                        userAccount.getEmail(),
                        userAccount.getPassword(),
                        userAccount.getCalorieGoal()
                ));
                break;
            }
        }
        saveUsers(context, users);
    }

    public static void addFoodLog(Context context, FoodLog foodLog) {
        UserAccount currentUser = getCurrentUser(context);
        if (currentUser == null) {
            return;
        }

        List<FoodLog> foodLogs = getFoodLogs(context);
        foodLogs.add(foodLog);
        saveFoodLogs(context, currentUser.getEmail(), foodLogs);
    }

    public static void replaceFoodLogs(Context context, List<FoodLog> foodLogs) {
        UserAccount currentUser = getCurrentUser(context);
        if (currentUser == null) {
            return;
        }
        saveFoodLogs(context, currentUser.getEmail(), foodLogs);
    }

    public static void cacheCurrentUser(Context context, UserAccount userAccount) {
        if (userAccount == null || userAccount.getEmail() == null || userAccount.getEmail().trim().isEmpty()) {
            return;
        }

        List<UserAccount> users = getUsers(context);
        boolean replaced = false;
        for (int i = 0; i < users.size(); i++) {
            UserAccount existingUser = users.get(i);
            if (existingUser.getEmail().equalsIgnoreCase(userAccount.getEmail())) {
                users.set(i, userAccount);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            users.add(userAccount);
        }
        saveUsers(context, users);
        setCurrentUserEmail(context, userAccount.getEmail());
    }

    public static List<FoodLog> getFoodLogs(Context context) {
        UserAccount currentUser = getCurrentUser(context);
        if (currentUser == null) {
            return new ArrayList<>();
        }

        String rawValue = getPrefs(context).getString(getFoodLogsKey(currentUser.getEmail()), "[]");
        List<FoodLog> foodLogs = new ArrayList<>();
        try {
            JSONArray jsonArray = new JSONArray(rawValue);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonObject = jsonArray.optJSONObject(i);
                if (jsonObject != null) {
                    foodLogs.add(FoodLog.fromJson(jsonObject));
                }
            }
        } catch (JSONException ignored) {
        }
        return foodLogs;
    }

    public static void clearFoodLogs(Context context) {
        UserAccount currentUser = getCurrentUser(context);
        if (currentUser == null) {
            return;
        }
        getPrefs(context).edit().putString(getFoodLogsKey(currentUser.getEmail()), "[]").apply();
    }

    private static void saveUsers(Context context, List<UserAccount> users) {
        JSONArray jsonArray = new JSONArray();
        for (UserAccount userAccount : users) {
            try {
                jsonArray.put(userAccount.toJson());
            } catch (JSONException ignored) {
            }
        }
        getPrefs(context).edit().putString(KEY_USERS, jsonArray.toString()).apply();
    }

    private static List<UserAccount> getUsers(Context context) {
        String rawValue = getPrefs(context).getString(KEY_USERS, "[]");
        List<UserAccount> users = new ArrayList<>();
        try {
            JSONArray jsonArray = new JSONArray(rawValue);
            for (int i = 0; i < jsonArray.length(); i++) {
                JSONObject jsonObject = jsonArray.optJSONObject(i);
                if (jsonObject != null) {
                    users.add(UserAccount.fromJson(jsonObject));
                }
            }
        } catch (JSONException ignored) {
        }
        return users;
    }

    private static void saveFoodLogs(Context context, String email, List<FoodLog> foodLogs) {
        JSONArray jsonArray = new JSONArray();
        for (FoodLog foodLog : foodLogs) {
            try {
                jsonArray.put(foodLog.toJson());
            } catch (JSONException ignored) {
            }
        }
        getPrefs(context).edit().putString(getFoodLogsKey(email), jsonArray.toString()).apply();
    }

    private static String getFoodLogsKey(String email) {
        return "food_logs_" + email.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "_");
    }

    private static void setCurrentUserEmail(Context context, String email) {
        getPrefs(context).edit().putString(KEY_CURRENT_USER_EMAIL, email).apply();
    }
}
