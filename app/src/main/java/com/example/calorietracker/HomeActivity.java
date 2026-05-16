package com.example.calorietracker;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HomeActivity extends AppCompatActivity {

    private NutritionRingView calorieRingView;
    private NutritionRingView proteinRingView;
    private NutritionRingView carbsRingView;
    private NutritionRingView fatsRingView;
    private ProgressBar calorieProgressBar;
    private TextView avatarText;
    private TextView dailyProgressPercentText;
    private TextView calorieGoalText;
    private TextView caloriesRemainingText;
    private TextView proteinGoalText;
    private TextView proteinRemainingText;
    private TextView proteinGoalHintText;
    private TextView mealsLoggedBadgeText;
    private TextView mealTitleOneText;
    private TextView mealMacroOneText;
    private TextView mealTitleTwoText;
    private TextView mealMacroTwoText;
    private LinearLayout sideMenuPane;
    private View drawerOverlay;
    private boolean drawerOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.homeRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        View dashboardContent = findViewById(R.id.dashboardContent);
        View calorieCard = findViewById(R.id.calorieCard);
        calorieRingView = findViewById(R.id.calorieRingView);
        proteinRingView = findViewById(R.id.proteinRingView);
        carbsRingView = findViewById(R.id.carbsRingView);
        fatsRingView = findViewById(R.id.fatsRingView);
        ImageButton menuButton = findViewById(R.id.menuButton);
        View manualEntryButton = findViewById(R.id.manualEntryButton);
        View labelScanButton = findViewById(R.id.labelScanButton);
        View foodScanButton = findViewById(R.id.foodScanButton);
        View statisticsButton = findViewById(R.id.statisticsButton);
        TextView navDashboardButton = findViewById(R.id.navDashboardButton);
        TextView navAddFoodButton = findViewById(R.id.navAddFoodButton);
        TextView navHistoryButton = findViewById(R.id.navHistoryButton);
        TextView navStatisticsButton = findViewById(R.id.navStatisticsButton);
        TextView navSettingsButton = findViewById(R.id.navSettingsButton);
        TextView navAboutButton = findViewById(R.id.navAboutButton);
        TextView navLogoutButton = findViewById(R.id.navLogoutButton);
        View bottomScanButton = findViewById(R.id.bottomScanButton);
        View bottomHistoryButton = findViewById(R.id.bottomHistoryButton);
        View bottomStatsButton = findViewById(R.id.bottomStatsButton);
        calorieProgressBar = findViewById(R.id.calorieProgressBar);
        avatarText = findViewById(R.id.avatarText);
        dailyProgressPercentText = findViewById(R.id.dailyProgressPercentText);
        calorieGoalText = findViewById(R.id.calorieGoalText);
        caloriesRemainingText = findViewById(R.id.caloriesRemainingText);
        proteinGoalText = findViewById(R.id.proteinGoalText);
        proteinRemainingText = findViewById(R.id.proteinRemainingText);
        proteinGoalHintText = findViewById(R.id.proteinGoalHintText);
        mealsLoggedBadgeText = findViewById(R.id.mealsLoggedBadgeText);
        mealTitleOneText = findViewById(R.id.mealTitleOneText);
        mealMacroOneText = findViewById(R.id.mealMacroOneText);
        mealTitleTwoText = findViewById(R.id.mealTitleTwoText);
        mealMacroTwoText = findViewById(R.id.mealMacroTwoText);
        sideMenuPane = findViewById(R.id.sideMenuPane);
        drawerOverlay = findViewById(R.id.drawerOverlay);

        DashboardSummary summary = buildDashboardSummary();
        applyDashboardText(summary);
        sideMenuPane.post(() -> sideMenuPane.setTranslationX(-sideMenuPane.getWidth()));
        playDashboardIntro(dashboardContent, calorieCard, summary);

        menuButton.setOnClickListener(v -> openDrawer());
        drawerOverlay.setOnClickListener(v -> closeDrawer());
        manualEntryButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, AddFoodActivity.class)));
        labelScanButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, LabelScanActivity.class)));
        foodScanButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, FoodScanActivity.class)));
        statisticsButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ReportActivity.class)));
        bottomScanButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, AddFoodActivity.class)));
        bottomHistoryButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, HistoryActivity.class)));
        bottomStatsButton.setOnClickListener(v ->
                startActivity(new Intent(HomeActivity.this, ReportActivity.class)));
        navDashboardButton.setOnClickListener(v -> closeDrawer());
        navAddFoodButton.setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(HomeActivity.this, AddFoodActivity.class));
        });
        navHistoryButton.setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(HomeActivity.this, HistoryActivity.class));
        });
        navStatisticsButton.setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(HomeActivity.this, ReportActivity.class));
        });
        navSettingsButton.setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(HomeActivity.this, SettingsActivity.class));
        });
        navAboutButton.setOnClickListener(v -> {
            closeDrawer();
            startActivity(new Intent(HomeActivity.this, AboutActivity.class));
        });
        navLogoutButton.setOnClickListener(v -> logout());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerOpen) {
                    closeDrawer();
                } else {
                    finish();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (calorieRingView == null) {
            return;
        }
        applyDashboardImmediate(buildDashboardSummary());
        if (FirebaseSyncManager.isSignedIn()) {
            FirebaseSyncManager.refreshCurrentUserCache(this, new FirebaseSyncManager.CompletionCallback() {
                @Override
                public void onSuccess() {
                    applyDashboardImmediate(buildDashboardSummary());
                }

                @Override
                public void onError(String message) {
                    applyDashboardImmediate(buildDashboardSummary());
                }
            });
        }
    }

    private void playDashboardIntro(View dashboardContent,
                                    View calorieCard,
                                    DashboardSummary summary) {
        dashboardContent.setAlpha(0f);
        dashboardContent.setTranslationY(28f);
        calorieProgressBar.setProgress(0);

        ObjectAnimator fade = ObjectAnimator.ofFloat(dashboardContent, View.ALPHA, 0f, 1f);
        ObjectAnimator slide = ObjectAnimator.ofFloat(dashboardContent, View.TRANSLATION_Y, 28f, 0f);
        ObjectAnimator cardScaleX = ObjectAnimator.ofFloat(calorieCard, View.SCALE_X, 0.96f, 1f);
        ObjectAnimator cardScaleY = ObjectAnimator.ofFloat(calorieCard, View.SCALE_Y, 0.96f, 1f);
        ObjectAnimator progress = ObjectAnimator.ofInt(calorieProgressBar, "progress", 0, summary.calorieProgressBarValue);
        ObjectAnimator calorieRing = ObjectAnimator.ofFloat(calorieRingView, "progressValue", 0f, summary.calorieProgress);
        ObjectAnimator proteinRing = ObjectAnimator.ofFloat(proteinRingView, "progressValue", 0f, summary.proteinProgress);
        ObjectAnimator carbsRing = ObjectAnimator.ofFloat(carbsRingView, "progressValue", 0f, summary.carbsProgress);
        ObjectAnimator fatsRing = ObjectAnimator.ofFloat(fatsRingView, "progressValue", 0f, summary.fatsProgress);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(fade, slide, cardScaleX, cardScaleY, progress,
                calorieRing, proteinRing, carbsRing, fatsRing);
        set.setDuration(650);
        set.start();
    }

    private DashboardSummary buildDashboardSummary() {
        UserAccount currentUser = AppPreferences.getCurrentUser(this);
        List<FoodLog> allLogs = AppPreferences.getFoodLogs(this);
        List<FoodLog> todayLogs = new ArrayList<>();

        for (FoodLog foodLog : allLogs) {
            if (isSameDay(foodLog.getTimestamp(), System.currentTimeMillis())) {
                todayLogs.add(foodLog);
            }
        }

        double totalCalories = 0;
        double totalProtein = 0;
        double totalCarbs = 0;
        double totalFats = 0;
        for (FoodLog foodLog : todayLogs) {
            totalCalories += foodLog.getCalories();
            totalProtein += foodLog.getProtein();
            totalCarbs += foodLog.getCarbs();
            totalFats += foodLog.getFats();
        }

        int goal = currentUser != null ? currentUser.getCalorieGoal() : 2000;
        int proteinGoal = currentUser != null ? currentUser.getDailyProteinTarget() : 0;
        double remaining = Math.max(0, goal - totalCalories);
        double remainingProtein = proteinGoal <= 0 ? 0 : Math.max(0, proteinGoal - totalProtein);
        int totalMacroCalories = (int) Math.round((totalProtein * 4) + (totalCarbs * 4) + (totalFats * 9));

        DashboardSummary summary = new DashboardSummary();
        summary.avatarLabel = getAvatarLabel(currentUser);
        summary.goal = goal;
        summary.proteinGoal = proteinGoal;
        summary.totalCalories = totalCalories;
        summary.totalProtein = totalProtein;
        summary.totalCarbs = totalCarbs;
        summary.totalFats = totalFats;
        summary.remainingCalories = remaining;
        summary.remainingProtein = remainingProtein;
        summary.mealCount = todayLogs.size();
        summary.progressPercent = goal == 0 ? 0 : (int) Math.round((Math.min(totalCalories, goal) * 100d) / goal);
        summary.calorieProgress = goal == 0 ? 0f : Math.min(1f, (float) (totalCalories / goal));
        summary.calorieProgressBarValue = (int) Math.min(goal, Math.round(totalCalories));
        summary.proteinProgress = totalMacroCalories == 0 ? 0f : Math.min(1f, (float) ((totalProtein * 4) / totalMacroCalories));
        summary.carbsProgress = totalMacroCalories == 0 ? 0f : Math.min(1f, (float) ((totalCarbs * 4) / totalMacroCalories));
        summary.fatsProgress = totalMacroCalories == 0 ? 0f : Math.min(1f, (float) ((totalFats * 9) / totalMacroCalories));

        if (todayLogs.isEmpty()) {
            summary.mealOneTitle = getString(R.string.sample_meal_one);
            summary.mealOneMacro = getString(R.string.sample_meal_one_macro);
            summary.mealTwoTitle = getString(R.string.sample_meal_two);
            summary.mealTwoMacro = getString(R.string.sample_meal_two_macro);
        } else {
            FoodLog latestLog = todayLogs.get(todayLogs.size() - 1);
            summary.mealOneTitle = latestLog.getFoodName();
            summary.mealOneMacro = formatFoodLog(latestLog);

            if (todayLogs.size() > 1) {
                FoodLog previousLog = todayLogs.get(todayLogs.size() - 2);
                summary.mealTwoTitle = previousLog.getFoodName();
                summary.mealTwoMacro = formatFoodLog(previousLog);
            } else {
                summary.mealTwoTitle = getString(R.string.meal_single_saved_title);
                summary.mealTwoMacro = getString(R.string.meal_single_saved_hint);
            }
        }

        return summary;
    }

    private void applyDashboardText(DashboardSummary summary) {
        avatarText.setText(summary.avatarLabel);
        calorieProgressBar.setMax(summary.goal);
        dailyProgressPercentText.setText(getString(R.string.daily_progress_complete_format, summary.progressPercent));
        calorieGoalText.setText(getResources().getQuantityString(
                R.plurals.daily_goal_target,
                summary.goal,
                summary.goal
        ));
        caloriesRemainingText.setText(getString(R.string.calories_remaining_format, format(summary.remainingCalories)));
        if (summary.proteinGoal > 0) {
            proteinGoalText.setText(getString(R.string.protein_goal_format, summary.proteinGoal));
            if (summary.remainingProtein > 0) {
                proteinRemainingText.setText(getString(R.string.protein_remaining_format, format(summary.remainingProtein)));
            } else {
                proteinRemainingText.setText(getString(R.string.protein_target_reached));
            }
            proteinGoalHintText.setText(getString(R.string.protein_goal_hint));
        } else {
            proteinGoalText.setText(getString(R.string.protein_profile_missing_title));
            proteinRemainingText.setText(getString(R.string.protein_profile_missing_body));
            proteinGoalHintText.setText(getString(R.string.protein_profile_missing_hint));
        }
        mealsLoggedBadgeText.setText(
                getResources().getQuantityString(
                        R.plurals.meals_logged_count,
                        summary.mealCount,
                        summary.mealCount
                )
        );
        mealTitleOneText.setText(summary.mealOneTitle);
        mealMacroOneText.setText(summary.mealOneMacro);
        mealTitleTwoText.setText(summary.mealTwoTitle);
        mealMacroTwoText.setText(summary.mealTwoMacro);

        calorieRingView.setRingData(format(summary.totalCalories), getString(R.string.calorie_ring_unit), 0f, getColorCompat(R.color.app_primary));
        proteinRingView.setRingData(format(summary.totalProtein), getString(R.string.protein_ring_label), 0f, getColorCompat(R.color.macro_protein));
        carbsRingView.setRingData(format(summary.totalCarbs), getString(R.string.carbs_ring_label), 0f, getColorCompat(R.color.macro_carbs));
        fatsRingView.setRingData(format(summary.totalFats), getString(R.string.fats_ring_label), 0f, getColorCompat(R.color.macro_fats));
    }

    private void applyDashboardImmediate(DashboardSummary summary) {
        applyDashboardText(summary);
        calorieProgressBar.setProgress(summary.calorieProgressBarValue);
        calorieRingView.setProgressValue(summary.calorieProgress);
        proteinRingView.setProgressValue(summary.proteinProgress);
        carbsRingView.setProgressValue(summary.carbsProgress);
        fatsRingView.setProgressValue(summary.fatsProgress);
    }

    private int getColorCompat(int colorResId) {
        return androidx.core.content.ContextCompat.getColor(this, colorResId);
    }

    private void openDrawer() {
        if (drawerOpen) {
            return;
        }

        drawerOpen = true;
        drawerOverlay.setVisibility(View.VISIBLE);
        sideMenuPane.setVisibility(View.VISIBLE);

        ObjectAnimator overlayFade = ObjectAnimator.ofFloat(drawerOverlay, View.ALPHA, 0f, 1f);
        ObjectAnimator drawerSlide = ObjectAnimator.ofFloat(sideMenuPane, View.TRANSLATION_X,
                -sideMenuPane.getWidth(), 0f);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(overlayFade, drawerSlide);
        set.setDuration(260);
        set.start();
    }

    private void closeDrawer() {
        if (!drawerOpen) {
            return;
        }

        drawerOpen = false;
        ObjectAnimator overlayFade = ObjectAnimator.ofFloat(drawerOverlay, View.ALPHA, 1f, 0f);
        ObjectAnimator drawerSlide = ObjectAnimator.ofFloat(sideMenuPane, View.TRANSLATION_X,
                0f, -sideMenuPane.getWidth());

        AnimatorSet set = new AnimatorSet();
        set.playTogether(overlayFade, drawerSlide);
        set.setDuration(220);
        set.start();
        drawerOverlay.postDelayed(() -> {
            if (!drawerOpen) {
                drawerOverlay.setVisibility(View.GONE);
                sideMenuPane.setVisibility(View.INVISIBLE);
            }
        }, 230);
    }

    private void logout() {
        FirebaseSyncManager.signOut(this);
        Intent intent = new Intent(HomeActivity.this, WelcomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private boolean isSameDay(long firstTimestamp, long secondTimestamp) {
        Calendar first = Calendar.getInstance();
        first.setTimeInMillis(firstTimestamp);
        Calendar second = Calendar.getInstance();
        second.setTimeInMillis(secondTimestamp);
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR)
                && first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR);
    }

    private String getAvatarLabel(UserAccount currentUser) {
        if (currentUser == null) {
            return "U";
        }
        String source = currentUser.getName();
        if (source == null || source.trim().isEmpty()) {
            source = currentUser.getUsername();
        }
        if (source == null || source.trim().isEmpty()) {
            return "U";
        }
        return source.substring(0, 1).toUpperCase(Locale.US);
    }

    private String formatFoodLog(FoodLog foodLog) {
        return format(foodLog.getCalories()) + " kcal | P "
                + format(foodLog.getProtein()) + "g | C "
                + format(foodLog.getCarbs()) + "g | F "
                + format(foodLog.getFats()) + "g";
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }

    private static class DashboardSummary {
        String avatarLabel;
        int goal;
        int proteinGoal;
        double totalCalories;
        double totalProtein;
        double totalCarbs;
        double totalFats;
        double remainingCalories;
        double remainingProtein;
        int mealCount;
        int progressPercent;
        int calorieProgressBarValue;
        float calorieProgress;
        float proteinProgress;
        float carbsProgress;
        float fatsProgress;
        String mealOneTitle;
        String mealOneMacro;
        String mealTwoTitle;
        String mealTwoMacro;
    }
}
