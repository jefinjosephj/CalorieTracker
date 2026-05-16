package com.example.calorietracker;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private TextView calorieGoalValueText;
    private EditText calorieGoalInput;
    private EditText settingsGenderInput;
    private EditText settingsWeightInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ScrollView settingsScrollView = findViewById(R.id.settingsRoot);
        FormUiHelper.applyKeyboardAwareInsets(settingsScrollView);

        Button backButton = findViewById(R.id.backFromSettingsButton);
        Button lightModeButton = findViewById(R.id.lightModeButton);
        Button darkModeButton = findViewById(R.id.darkModeButton);
        Button saveCalorieGoalButton = findViewById(R.id.saveCalorieGoalButton);
        Button saveProfileMetricsButton = findViewById(R.id.saveProfileMetricsButton);
        Button clearFoodLogsButton = findViewById(R.id.clearFoodLogsButton);
        calorieGoalValueText = findViewById(R.id.calorieGoalValueText);
        TextView themeModeStatusText = findViewById(R.id.themeModeStatusText);
        calorieGoalInput = findViewById(R.id.calorieGoalInput);
        settingsGenderInput = findViewById(R.id.settingsGenderInput);
        settingsWeightInput = findViewById(R.id.settingsWeightInput);
        FormUiHelper.bindScrollOnFocus(settingsScrollView,
                calorieGoalInput, settingsGenderInput, settingsWeightInput);
        backButton.setOnClickListener(v -> finish());

        bindCurrentUser(AppPreferences.getCurrentUser(this));
        updateThemeStatus(themeModeStatusText);

        lightModeButton.setOnClickListener(v -> {
            AppPreferences.setThemeMode(this, AppPreferences.THEME_LIGHT);
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            recreate();
        });

        darkModeButton.setOnClickListener(v -> {
            AppPreferences.setThemeMode(this, AppPreferences.THEME_DARK);
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            recreate();
        });

        saveCalorieGoalButton.setOnClickListener(v ->
                saveCalorieGoal(calorieGoalInput, calorieGoalValueText));
        saveProfileMetricsButton.setOnClickListener(v ->
                saveProfileMetrics(settingsGenderInput, settingsWeightInput));
        clearFoodLogsButton.setOnClickListener(v -> confirmClearFoodLogs());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!FirebaseSyncManager.isSignedIn()) {
            return;
        }
        FirebaseSyncManager.refreshCurrentUserCache(this, new FirebaseSyncManager.CompletionCallback() {
            @Override
            public void onSuccess() {
                bindCurrentUser(AppPreferences.getCurrentUser(SettingsActivity.this));
            }

            @Override
            public void onError(String message) {
                bindCurrentUser(AppPreferences.getCurrentUser(SettingsActivity.this));
            }
        });
    }

    private void updateThemeStatus(TextView themeModeStatusText) {
        String themeMode = AppPreferences.getThemeMode(this);
        if (AppPreferences.THEME_DARK.equals(themeMode)) {
            themeModeStatusText.setText(getString(R.string.theme_mode_dark));
        } else {
            themeModeStatusText.setText(getString(R.string.theme_mode_light));
        }
    }

    private void saveCalorieGoal(EditText calorieGoalInput, TextView calorieGoalValueText) {
        String goalText = calorieGoalInput.getText().toString().trim();
        if (TextUtils.isEmpty(goalText)) {
            calorieGoalInput.setError(getString(R.string.calorie_goal_required));
            return;
        }

        int calorieGoal;
        try {
            calorieGoal = Integer.parseInt(goalText);
        } catch (NumberFormatException exception) {
            calorieGoalInput.setError(getString(R.string.calorie_goal_invalid));
            return;
        }

        if (calorieGoal < 500 || calorieGoal > 10000) {
            calorieGoalInput.setError(getString(R.string.calorie_goal_range_error));
            return;
        }

        if (AppPreferences.getCurrentUser(this) == null) {
            Toast.makeText(this, R.string.calorie_goal_user_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseSyncManager.updateCalorieGoal(this, calorieGoal, new FirebaseSyncManager.CompletionCallback() {
            @Override
            public void onSuccess() {
                calorieGoalValueText.setText(getString(R.string.calorie_goal_value_format, String.valueOf(calorieGoal)));
                calorieGoalInput.setText(String.valueOf(calorieGoal));
                calorieGoalInput.clearFocus();
                Toast.makeText(SettingsActivity.this, R.string.calorie_goal_saved_message, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SettingsActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfileMetrics(EditText genderInput, EditText weightInput) {
        String gender = genderInput.getText().toString().trim();
        if (TextUtils.isEmpty(gender)) {
            genderInput.setError(getString(R.string.gender_required));
            return;
        }

        String normalizedGender = gender.toLowerCase(Locale.ROOT);
        if (!("male".equals(normalizedGender) || "female".equals(normalizedGender) || "other".equals(normalizedGender))) {
            genderInput.setError(getString(R.string.gender_invalid));
            return;
        }

        String weightText = weightInput.getText().toString().trim();
        if (TextUtils.isEmpty(weightText)) {
            weightInput.setError(getString(R.string.weight_required));
            return;
        }

        double weightKg;
        try {
            weightKg = Double.parseDouble(weightText);
        } catch (NumberFormatException exception) {
            weightInput.setError(getString(R.string.weight_invalid));
            return;
        }

        if (weightKg < 20 || weightKg > 300) {
            weightInput.setError(getString(R.string.weight_range_error));
            return;
        }

        if (AppPreferences.getCurrentUser(this) == null) {
            Toast.makeText(this, R.string.calorie_goal_user_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        String displayGender = normalizeGender(gender);
        FirebaseSyncManager.updateHealthProfile(this, displayGender, weightKg, new FirebaseSyncManager.CompletionCallback() {
            @Override
            public void onSuccess() {
                genderInput.setText(displayGender);
                weightInput.setText(formatWeight(weightKg));
                genderInput.clearFocus();
                weightInput.clearFocus();
                Toast.makeText(SettingsActivity.this, R.string.profile_metrics_saved_message, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(SettingsActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String normalizeGender(String gender) {
        String trimmed = gender == null ? "" : gender.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.substring(0, 1).toUpperCase(Locale.ROOT) + trimmed.substring(1);
    }

    private String formatWeight(double weightKg) {
        if (weightKg == Math.floor(weightKg)) {
            return String.valueOf((int) weightKg);
        }
        return String.valueOf(weightKg);
    }

    private void confirmClearFoodLogs() {
        if (AppPreferences.getCurrentUser(this) == null) {
            Toast.makeText(this, R.string.calorie_goal_user_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_data_dialog_title)
                .setMessage(R.string.reset_data_dialog_message)
                .setNegativeButton(R.string.reset_data_cancel, null)
                .setPositiveButton(R.string.reset_data_confirm, (dialog, which) -> {
                    FirebaseSyncManager.clearFoodLogs(this, new FirebaseSyncManager.CompletionCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(SettingsActivity.this, R.string.clear_food_logs_success, Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(SettingsActivity.this, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }

    private void bindCurrentUser(UserAccount currentUser) {
        int calorieGoal = currentUser != null ? currentUser.getCalorieGoal() : 2000;
        calorieGoalValueText.setText(getString(R.string.calorie_goal_value_format, String.valueOf(calorieGoal)));
        calorieGoalInput.setText(String.valueOf(calorieGoal));
        if (currentUser != null) {
            settingsGenderInput.setText(currentUser.getGender());
            settingsWeightInput.setText(currentUser.getWeightKg() > 0 ? formatWeight(currentUser.getWeightKg()) : "");
        } else {
            settingsGenderInput.setText("");
            settingsWeightInput.setText("");
        }
    }
}
