package com.example.calorietracker;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReportActivity extends AppCompatActivity {

    private static final int DEFAULT_DAILY_GOAL = 2000;
    private int dailyGoal = DEFAULT_DAILY_GOAL;
    private int dailyProteinGoal = 0;
    private String currentFoodName;
    private double currentQuantity;
    private double currentCalories;
    private double currentProtein;
    private double currentCarbs;
    private double currentFats;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.reportRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Button backButton = findViewById(R.id.backFromReportButton);
        Button generatePdfButton = findViewById(R.id.generatePdfButton);
        backButton.setOnClickListener(v -> finish());
        generatePdfButton.setOnClickListener(v -> generatePdfFromStatistics());

        UserAccount currentUser = AppPreferences.getCurrentUser(this);
        if (currentUser != null) {
            dailyGoal = currentUser.getCalorieGoal();
            dailyProteinGoal = currentUser.getDailyProteinTarget();
        }

        currentFoodName = getIntent().getStringExtra("food_name");
        currentQuantity = getIntent().getDoubleExtra("quantity", 0);
        currentCalories = getIntent().getDoubleExtra("calories", 0);
        currentProtein = getIntent().getDoubleExtra("protein", 0);
        currentCarbs = getIntent().getDoubleExtra("carbs", 0);
        currentFats = getIntent().getDoubleExtra("fats", 0);

        if (currentFoodName == null || currentFoodName.trim().isEmpty() || currentCalories <= 0) {
            loadTodaySummaryFromPreferences();
        }

        bindReport(currentFoodName, currentQuantity, currentCalories, currentProtein, currentCarbs, currentFats);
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
                UserAccount currentUser = AppPreferences.getCurrentUser(ReportActivity.this);
                if (currentUser != null) {
                    dailyGoal = currentUser.getCalorieGoal();
                    dailyProteinGoal = currentUser.getDailyProteinTarget();
                }
                if (currentFoodName == null || currentFoodName.trim().isEmpty() || currentCalories <= 0) {
                    loadTodaySummaryFromPreferences();
                }
                bindReport(currentFoodName, currentQuantity, currentCalories, currentProtein, currentCarbs, currentFats);
            }

            @Override
            public void onError(String message) {
                if (currentFoodName == null || currentFoodName.trim().isEmpty() || currentCalories <= 0) {
                    loadTodaySummaryFromPreferences();
                    bindReport(currentFoodName, currentQuantity, currentCalories, currentProtein, currentCarbs, currentFats);
                }
            }
        });
    }

    private void bindReport(String foodName, double quantity, double calories, double protein,
                            double carbs, double fats) {
        TextView foodNameText = findViewById(R.id.reportFoodNameText);
        TextView quantityText = findViewById(R.id.reportQuantityText);
        TextView totalWeekValue = findViewById(R.id.statTotalWeekValue);
        TextView dailyAverageValue = findViewById(R.id.statDailyAverageValue);
        TextView daysLoggedValue = findViewById(R.id.statDaysLoggedValue);
        TextView highestDayValue = findViewById(R.id.statHighestDayValue);
        TextView goalUsageText = findViewById(R.id.reportGoalUsageText);
        TextView remainingText = findViewById(R.id.reportRemainingText);
        TextView proteinGoalText = findViewById(R.id.reportProteinGoalText);
        TextView proteinRemainingText = findViewById(R.id.reportProteinRemainingText);
        TextView proteinCaloriesText = findViewById(R.id.reportProteinCaloriesText);
        TextView carbCaloriesText = findViewById(R.id.reportCarbCaloriesText);
        TextView fatCaloriesText = findViewById(R.id.reportFatCaloriesText);
        TextView insightOneText = findViewById(R.id.insightOneText);
        TextView insightTwoText = findViewById(R.id.insightTwoText);
        TextView insightThreeText = findViewById(R.id.insightThreeText);
        ProgressBar proteinBar = findViewById(R.id.reportProteinBar);
        ProgressBar carbBar = findViewById(R.id.reportCarbBar);
        ProgressBar fatBar = findViewById(R.id.reportFatBar);
        ProgressBar goalProgressBar = findViewById(R.id.reportGoalProgressBar);
        NutritionRingView calorieRing = findViewById(R.id.reportCaloriesRing);
        NutritionRingView proteinRing = findViewById(R.id.reportProteinRing);
        NutritionRingView carbsRing = findViewById(R.id.reportCarbsRing);
        NutritionRingView fatsRing = findViewById(R.id.reportFatsRing);

        double remaining = Math.max(0, dailyGoal - calories);
        double remainingProtein = dailyProteinGoal <= 0 ? 0 : Math.max(0, dailyProteinGoal - protein);
        int goalUsedPercentage = dailyGoal == 0 ? 0 : (int) Math.round((calories * 100d) / dailyGoal);
        int proteinCalories = (int) Math.round(protein * 4);
        int carbCalories = (int) Math.round(carbs * 4);
        int fatCalories = (int) Math.round(fats * 9);
        int totalMacroCalories = proteinCalories + carbCalories + fatCalories;
        boolean hasData = foodName != null && !foodName.trim().isEmpty() && calories > 0;
        double[] weeklyCalories = buildWeeklyCalories();
        double weeklyTotal = 0;
        double highestDay = 0;
        int daysLogged = 0;

        for (double entry : weeklyCalories) {
            weeklyTotal += entry;
            if (entry > 0) {
                daysLogged++;
            }
            if (entry > highestDay) {
                highestDay = entry;
            }
        }

        double dailyAverage = daysLogged == 0 ? 0 : weeklyTotal / daysLogged;

        if (hasData) {
            foodNameText.setText(foodName);
            if ("Today summary".equalsIgnoreCase(foodName)) {
                quantityText.setText(getResources().getQuantityString(
                        R.plurals.report_saved_meals_count,
                        (int) quantity,
                        (int) quantity
                ));
            } else {
                quantityText.setText(getString(R.string.report_quantity_format, format(quantity)));
            }
            totalWeekValue.setText(format(weeklyTotal));
            dailyAverageValue.setText(format(dailyAverage));
            daysLoggedValue.setText(String.valueOf(daysLogged));
            highestDayValue.setText(format(highestDay));
            goalProgressBar.setMax(dailyGoal);
            goalUsageText.setText(getString(
                    R.string.report_goal_usage_format,
                    String.valueOf(goalUsedPercentage),
                    String.valueOf(dailyGoal)
            ));
            remainingText.setText(getString(
                    R.string.report_remaining_kcal_format,
                    getString(R.string.remaining_after_meal),
                    format(remaining)
            ));
            if (dailyProteinGoal > 0) {
                proteinGoalText.setText(getString(R.string.protein_goal_format, dailyProteinGoal));
                if (remainingProtein > 0) {
                    proteinRemainingText.setText(getString(R.string.protein_remaining_format, format(remainingProtein)));
                } else {
                    proteinRemainingText.setText(getString(R.string.protein_target_reached));
                }
            } else {
                proteinGoalText.setText(getString(R.string.protein_profile_missing_title));
                proteinRemainingText.setText(getString(R.string.protein_profile_missing_body));
            }
            proteinCaloriesText.setText(getString(
                    R.string.report_nutrient_calories_format,
                    getString(R.string.protein_calories),
                    String.valueOf(proteinCalories)
            ));
            carbCaloriesText.setText(getString(
                    R.string.report_nutrient_calories_format,
                    getString(R.string.carb_calories),
                    String.valueOf(carbCalories)
            ));
            fatCaloriesText.setText(getString(
                    R.string.report_nutrient_calories_format,
                    getString(R.string.fat_calories),
                    String.valueOf(fatCalories)
            ));
            applyInsights(insightOneText, insightTwoText, insightThreeText);
        } else {
            foodNameText.setText(getString(R.string.statistics_empty_title));
            quantityText.setText(getString(R.string.statistics_empty_subtitle));
            totalWeekValue.setText(getString(R.string.not_available_short));
            dailyAverageValue.setText(getString(R.string.not_available_short));
            daysLoggedValue.setText(getString(R.string.not_available_short));
            highestDayValue.setText(getString(R.string.not_available_short));
            goalUsageText.setText(getString(R.string.not_available_short));
            remainingText.setText(getString(R.string.not_available_short));
            proteinGoalText.setText(getString(R.string.not_available_short));
            proteinRemainingText.setText(getString(R.string.not_available_short));
            proteinCaloriesText.setText(getString(R.string.not_available_short));
            carbCaloriesText.setText(getString(R.string.not_available_short));
            fatCaloriesText.setText(getString(R.string.not_available_short));
            insightOneText.setText(getString(R.string.report_no_data_insight_one));
            insightTwoText.setText(getString(R.string.report_no_data_insight_two));
            insightThreeText.setText(getString(R.string.report_no_data_insight_three));
        }

        calorieRing.setRingData(format(calories), "kcal", 0f,
                ContextCompat.getColor(this, R.color.app_primary));
        proteinRing.setRingData(format(protein), "Protein", 0f,
                ContextCompat.getColor(this, R.color.macro_protein));
        carbsRing.setRingData(format(carbs), "Carbs", 0f,
                ContextCompat.getColor(this, R.color.macro_carbs));
        fatsRing.setRingData(format(fats), "Fats", 0f,
                ContextCompat.getColor(this, R.color.macro_fats));

        goalProgressBar.setProgress(0);
        proteinBar.setProgress(0);
        carbBar.setProgress(0);
        fatBar.setProgress(0);
        playIntro(goalProgressBar, calorieRing, proteinRing, carbsRing, fatsRing,
                proteinBar, carbBar, fatBar,
                dailyGoal == 0 ? 0 : calories / dailyGoal,
                getMacroShare(proteinCalories, totalMacroCalories),
                getMacroShare(carbCalories, totalMacroCalories),
                getMacroShare(fatCalories, totalMacroCalories),
                (int) Math.min(dailyGoal, Math.round(calories)));
        bindWeeklyChart(weeklyCalories, hasData);
    }

    private void bindWeeklyChart(double[] weeklyCalories, boolean hasData) {
        int[] barIds = new int[]{
                R.id.chartBarSun, R.id.chartBarMon, R.id.chartBarTue, R.id.chartBarWed,
                R.id.chartBarThu, R.id.chartBarFri, R.id.chartBarSat
        };
        int[] valueIds = new int[]{
                R.id.chartValueSun, R.id.chartValueMon, R.id.chartValueTue, R.id.chartValueWed,
                R.id.chartValueThu, R.id.chartValueFri, R.id.chartValueSat
        };

        double max = 1;
        for (double entry : weeklyCalories) {
            if (entry > max) {
                max = entry;
            }
        }

        for (int i = 0; i < barIds.length; i++) {
            View bar = findViewById(barIds[i]);
            TextView value = findViewById(valueIds[i]);
            int height = hasData ? (int) Math.max(16, Math.round((weeklyCalories[i] / max) * 116)) : 16;
            ViewGroup.LayoutParams params = bar.getLayoutParams();
            params.height = height;
            bar.setLayoutParams(params);
            value.setText(hasData ? format(weeklyCalories[i]) : getString(R.string.not_available_short));
        }
    }

    private void playIntro(ProgressBar goalProgressBar,
                           NutritionRingView calorieRing,
                           NutritionRingView proteinRing,
                           NutritionRingView carbsRing,
                           NutritionRingView fatsRing,
                           ProgressBar proteinBar,
                           ProgressBar carbBar,
                           ProgressBar fatBar,
                           double calorieProgress,
                           double proteinProgress,
                           double carbsProgress,
                           double fatsProgress,
                           int goalProgressValue) {
        ObjectAnimator progressAnimator = ObjectAnimator.ofInt(goalProgressBar, "progress", 0, goalProgressValue);
        ObjectAnimator calorieAnimator = ObjectAnimator.ofFloat(calorieRing, "progressValue", 0f, (float) calorieProgress);
        ObjectAnimator proteinAnimator = ObjectAnimator.ofFloat(proteinRing, "progressValue", 0f, (float) proteinProgress);
        ObjectAnimator carbsAnimator = ObjectAnimator.ofFloat(carbsRing, "progressValue", 0f, (float) carbsProgress);
        ObjectAnimator fatsAnimator = ObjectAnimator.ofFloat(fatsRing, "progressValue", 0f, (float) fatsProgress);
        ObjectAnimator proteinBarAnimator = ObjectAnimator.ofInt(proteinBar, "progress", 0, (int) Math.round(proteinProgress * 100));
        ObjectAnimator carbBarAnimator = ObjectAnimator.ofInt(carbBar, "progress", 0, (int) Math.round(carbsProgress * 100));
        ObjectAnimator fatBarAnimator = ObjectAnimator.ofInt(fatBar, "progress", 0, (int) Math.round(fatsProgress * 100));

        AnimatorSet set = new AnimatorSet();
        set.playTogether(progressAnimator, calorieAnimator, proteinAnimator, carbsAnimator, fatsAnimator,
                proteinBarAnimator, carbBarAnimator, fatBarAnimator);
        set.setDuration(650);
        set.start();
    }

    private void generatePdfFromStatistics() {
        if (currentFoodName == null || currentFoodName.trim().isEmpty() || currentCalories <= 0) {
            Toast.makeText(this, R.string.no_data_report, Toast.LENGTH_SHORT).show();
            return;
        }

        PdfDocument document = new PdfDocument();
        PdfTheme theme = createPdfTheme();
        PdfRenderState state = startPdfPage(document, 1);

        int proteinCalories = (int) Math.round(currentProtein * 4);
        int carbCalories = (int) Math.round(currentCarbs * 4);
        int fatCalories = (int) Math.round(currentFats * 9);
        int totalMacroCalories = proteinCalories + carbCalories + fatCalories;
        int goalUsedPercentage = dailyGoal == 0 ? 0 : (int) Math.round((currentCalories * 100d) / dailyGoal);
        double remaining = Math.max(0, dailyGoal - currentCalories);
        double remainingProtein = dailyProteinGoal <= 0 ? 0 : Math.max(0, dailyProteinGoal - currentProtein);
        List<FoodLog> todayLogs = getTodayFoodLogs();
        double[] weeklyCalories = buildWeeklyCalories();
        double weeklyTotal = 0;
        double highestDay = 0;
        int daysLogged = 0;
        for (double entry : weeklyCalories) {
            weeklyTotal += entry;
            if (entry > 0) {
                daysLogged++;
            }
            if (entry > highestDay) {
                highestDay = entry;
            }
        }
        double dailyAverage = daysLogged == 0 ? 0 : weeklyTotal / daysLogged;
        String reportDate = new SimpleDateFormat("dd MMM yyyy", Locale.US).format(new Date());
        List<String> insights = buildInsightLines();
        double proteinShare = getMacroShare(proteinCalories, totalMacroCalories);
        double carbShare = getMacroShare(carbCalories, totalMacroCalories);
        double fatShare = getMacroShare(fatCalories, totalMacroCalories);
        int mealsLogged = todayLogs.size();
        int proteinGoalPercentage = dailyProteinGoal <= 0 ? 0 :
                (int) Math.min(100, Math.round((currentProtein * 100d) / dailyProteinGoal));

        drawReportBanner(state, theme, reportDate);

        ensurePdfSpace(document, state, 150, theme);
        float cardTop = state.y;
        drawStatCard(state.canvas, theme, 36, cardTop, 120, 72, "Tracked meals",
                String.valueOf(mealsLogged), "today");
        drawStatCard(state.canvas, theme, 163, cardTop, 120, 72, "Calories",
                format(currentCalories), "kcal");
        drawStatCard(state.canvas, theme, 290, cardTop, 120, 72, "Protein",
                format(currentProtein), "g");
        drawStatCard(state.canvas, theme, 417, cardTop, 142, 72, "Remaining",
                format(remaining), "kcal left");
        state.y += 94;

        ensurePdfSpace(document, state, 220, theme);
        drawSectionHeader(state, theme, "Goal & Intake Overview", "Structured daily target status");
        float tableTop = state.y;
        String[][] goalRows;
        if (dailyProteinGoal > 0) {
            goalRows = new String[][]{
                    {"Daily calorie goal", dailyGoal + " kcal"},
                    {"Calories used today", format(currentCalories) + " kcal"},
                    {"Calories remaining", format(remaining) + " kcal"},
                    {"Protein target", dailyProteinGoal + " g"},
                    {"Protein left today", format(remainingProtein) + " g"}
            };
        } else {
            goalRows = new String[][]{
                    {"Daily calorie goal", dailyGoal + " kcal"},
                    {"Calories used today", format(currentCalories) + " kcal"},
                    {"Calories remaining", format(remaining) + " kcal"},
                    {"Protein target", "Set gender and weight in profile"},
                    {"Protein left today", "Available after profile setup"}
            };
        }
        drawKeyValueTable(state.canvas, theme, 36, tableTop, 523, goalRows);
        state.y = (int) (tableTop + (goalRows.length * 30) + 24);
        drawProgressTrack(state.canvas, theme, 36, state.y, 523, "Calorie goal used",
                goalUsedPercentage + "%", Math.min(1f, dailyGoal == 0 ? 0f : (float) (currentCalories / dailyGoal)),
                Color.rgb(15, 139, 141));
        state.y += 34;
        drawProgressTrack(state.canvas, theme, 36, state.y, 523, "Protein target used",
                dailyProteinGoal > 0 ? proteinGoalPercentage + "%" : "Profile required",
                dailyProteinGoal > 0 ? Math.min(1f, (float) currentProtein / dailyProteinGoal) : 0f,
                Color.rgb(55, 114, 255));
        state.y += 38;

        ensurePdfSpace(document, state, 170, theme);
        drawSectionHeader(state, theme, "Macro Visualization", "App-style bar view for macro split");
        drawMacroBar(state.canvas, theme, 36, state.y, 523, "Protein",
                format(currentProtein) + " g  |  " + proteinCalories + " kcal",
                proteinShare, Color.rgb(55, 114, 255));
        state.y += 36;
        drawMacroBar(state.canvas, theme, 36, state.y, 523, "Carbs",
                format(currentCarbs) + " g  |  " + carbCalories + " kcal",
                carbShare, Color.rgb(255, 159, 28));
        state.y += 36;
        drawMacroBar(state.canvas, theme, 36, state.y, 523, "Fats",
                format(currentFats) + " g  |  " + fatCalories + " kcal",
                fatShare, Color.rgb(232, 93, 142));
        state.y += 44;

        ensurePdfSpace(document, state, 205, theme);
        drawSectionHeader(state, theme, "Weekly Trend", "Seven-day intake snapshot");
        drawStatCard(state.canvas, theme, 36, state.y, 120, 60, "This week", format(weeklyTotal), "kcal");
        drawStatCard(state.canvas, theme, 163, state.y, 120, 60, "Average", format(dailyAverage), "kcal");
        drawStatCard(state.canvas, theme, 290, state.y, 120, 60, "Days logged", String.valueOf(daysLogged), "days");
        drawStatCard(state.canvas, theme, 417, state.y, 142, 60, "Highest day", format(highestDay), "kcal");
        state.y += 78;
        drawWeeklyChart(state.canvas, theme, 36, state.y, 523, 100, weeklyCalories);
        state.y += 126;

        ensurePdfSpace(document, state, 110, theme);
        drawSectionHeader(state, theme, "Meal Breakdown", "Saved meals for the current day");
        drawMealTableHeader(state.canvas, theme, 36, state.y);
        state.y += 28;
        if (todayLogs.isEmpty()) {
            state.canvas.drawText("No saved meals available for today.", 46, state.y + 18, theme.bodyPaint);
            state.y += 40;
        } else {
            for (int i = 0; i < todayLogs.size(); i++) {
                FoodLog foodLog = todayLogs.get(i);
                if (state.y + 34 > 792) {
                    startNextPdfPage(document, state, theme);
                    drawSectionHeader(state, theme, "Meal Breakdown (continued)", "Saved meals for the current day");
                    drawMealTableHeader(state.canvas, theme, 36, state.y);
                    state.y += 28;
                }
                drawMealRow(state.canvas, theme, 36, state.y, i, foodLog);
                state.y += 34;
            }
        }

        ensurePdfSpace(document, state, 110, theme);
        drawSectionHeader(state, theme, "Top Foods & Notes", "Most frequent entries from your saved logs");
        for (int i = 0; i < insights.size(); i++) {
            state.y += drawWrappedText(state.canvas, theme.bodyPaint,
                    (i + 1) + ". " + insights.get(i), 48, state.y + 18, 500, 18) + 6;
            if (state.y > 792 && i < insights.size() - 1) {
                startNextPdfPage(document, state, theme);
                drawSectionHeader(state, theme, "Top Foods & Notes (continued)", "Most frequent entries from your saved logs");
            }
        }

        drawPdfFooter(state, theme);
        document.finishPage(state.page);

        File reportDirectory = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (reportDirectory == null) {
            Toast.makeText(this, R.string.report_failed, Toast.LENGTH_SHORT).show();
            document.close();
            return;
        }

        if (!reportDirectory.exists() && !reportDirectory.mkdirs()) {
            Toast.makeText(this, R.string.report_failed, Toast.LENGTH_SHORT).show();
            document.close();
            return;
        }

        File reportFile = new File(reportDirectory, buildReportFileName());

        try (FileOutputStream outputStream = new FileOutputStream(reportFile)) {
            document.writeTo(outputStream);
            Toast.makeText(this,
                    getString(R.string.report_saved_to_format, reportFile.getAbsolutePath()),
                    Toast.LENGTH_LONG).show();
            openGeneratedPdf(reportFile);
        } catch (IOException e) {
            Toast.makeText(this, getString(R.string.report_failed) + ": " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
        } finally {
            document.close();
        }
    }

    private void openGeneratedPdf(File reportFile) {
        Uri pdfUri;
        try {
            pdfUri = FileProvider.getUriForFile(
                    this,
                    BuildConfig.APPLICATION_ID + ".fileprovider",
                    reportFile
            );
        } catch (IllegalArgumentException exception) {
            Toast.makeText(this, R.string.pdf_open_failed, Toast.LENGTH_LONG).show();
            return;
        }

        try {
            Intent openPdfIntent = new Intent(Intent.ACTION_VIEW);
            openPdfIntent.setDataAndType(pdfUri, "application/pdf");
            openPdfIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            openPdfIntent.addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY);
            startActivity(Intent.createChooser(openPdfIntent, getString(R.string.open_pdf_chooser_title)));
        } catch (ActivityNotFoundException exception) {
            shareGeneratedPdf(pdfUri);
        }
    }

    private void shareGeneratedPdf(Uri pdfUri) {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_pdf_chooser_title)));
        } catch (Exception exception) {
            Toast.makeText(this, R.string.pdf_share_failed, Toast.LENGTH_LONG).show();
        }
    }

    private PdfTheme createPdfTheme() {
        PdfTheme theme = new PdfTheme();

        theme.headerFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.headerFillPaint.setColor(Color.rgb(15, 139, 141));

        theme.sectionFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.sectionFillPaint.setColor(Color.rgb(221, 246, 244));

        theme.cardFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.cardFillPaint.setColor(Color.WHITE);

        theme.altRowFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.altRowFillPaint.setColor(Color.rgb(242, 235, 255));

        theme.chartFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.chartFillPaint.setColor(Color.rgb(232, 242, 255));

        theme.borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.borderPaint.setColor(Color.rgb(220, 229, 239));
        theme.borderPaint.setStyle(Paint.Style.STROKE);
        theme.borderPaint.setStrokeWidth(1.2f);

        theme.dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.dividerPaint.setColor(Color.rgb(220, 229, 239));
        theme.dividerPaint.setStrokeWidth(1f);

        theme.titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.titlePaint.setColor(Color.WHITE);
        theme.titlePaint.setTextSize(24);
        theme.titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        theme.subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.subtitlePaint.setColor(Color.rgb(223, 250, 248));
        theme.subtitlePaint.setTextSize(12);

        theme.sectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.sectionPaint.setColor(Color.rgb(31, 42, 36));
        theme.sectionPaint.setTextSize(16);
        theme.sectionPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        theme.cardLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.cardLabelPaint.setColor(Color.rgb(100, 115, 110));
        theme.cardLabelPaint.setTextSize(11);

        theme.cardValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.cardValuePaint.setColor(Color.rgb(12, 97, 105));
        theme.cardValuePaint.setTextSize(20);
        theme.cardValuePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        theme.cardValuePaint.setTextAlign(Paint.Align.CENTER);

        theme.cardUnitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.cardUnitPaint.setColor(Color.rgb(100, 115, 110));
        theme.cardUnitPaint.setTextSize(10);
        theme.cardUnitPaint.setTextAlign(Paint.Align.CENTER);

        theme.bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.bodyPaint.setColor(Color.rgb(31, 42, 36));
        theme.bodyPaint.setTextSize(12);

        theme.mutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.mutedPaint.setColor(Color.rgb(100, 115, 110));
        theme.mutedPaint.setTextSize(11);

        theme.valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.valuePaint.setColor(Color.rgb(31, 42, 36));
        theme.valuePaint.setTextSize(12);
        theme.valuePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        theme.valuePaint.setTextAlign(Paint.Align.RIGHT);

        theme.tableHeaderTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.tableHeaderTextPaint.setColor(Color.rgb(12, 97, 105));
        theme.tableHeaderTextPaint.setTextSize(11);
        theme.tableHeaderTextPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        theme.footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        theme.footerPaint.setColor(Color.rgb(100, 115, 110));
        theme.footerPaint.setTextSize(10);
        theme.footerPaint.setTextAlign(Paint.Align.CENTER);

        return theme;
    }

    private PdfRenderState startPdfPage(PdfDocument document, int pageNumber) {
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, pageNumber).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        PdfRenderState state = new PdfRenderState();
        state.page = page;
        state.canvas = page.getCanvas();
        state.pageNumber = pageNumber;
        state.y = 36;
        return state;
    }

    private void startNextPdfPage(PdfDocument document, PdfRenderState state, PdfTheme theme) {
        drawPdfFooter(state, theme);
        document.finishPage(state.page);
        state.pageNumber++;
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, state.pageNumber).create();
        state.page = document.startPage(pageInfo);
        state.canvas = state.page.getCanvas();
        state.y = 36;
    }

    private void ensurePdfSpace(PdfDocument document, PdfRenderState state, int requiredHeight, PdfTheme theme) {
        if (state.y + requiredHeight <= 800) {
            return;
        }
        startNextPdfPage(document, state, theme);
    }

    private String buildReportFileName() {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        return "meal_statistics_report_" + timestamp + ".pdf";
    }

    private void drawReportBanner(PdfRenderState state, PdfTheme theme, String reportDate) {
        state.canvas.drawRoundRect(36, state.y, 559, state.y + 78, 20, 20, theme.headerFillPaint);
        state.canvas.drawText("Structured Calorie Report", 56, state.y + 30, theme.titlePaint);
        state.canvas.drawText("Date: " + reportDate + "  |  Calorie Tracker daily statistics",
                56, state.y + 52, theme.subtitlePaint);
        state.y += 98;
    }

    private void drawSectionHeader(PdfRenderState state, PdfTheme theme, String title, String subtitle) {
        state.canvas.drawRoundRect(36, state.y, 559, state.y + 40, 14, 14, theme.sectionFillPaint);
        state.canvas.drawText(title, 50, state.y + 18, theme.sectionPaint);
        state.canvas.drawText(subtitle, 50, state.y + 33, theme.mutedPaint);
        state.y += 54;
    }

    private void drawStatCard(Canvas canvas, PdfTheme theme, float left, float top, float width, float height,
                              String label, String value, String unit) {
        float right = left + width;
        float bottom = top + height;
        canvas.drawRoundRect(left, top, right, bottom, 16, 16, theme.cardFillPaint);
        canvas.drawRoundRect(left, top, right, bottom, 16, 16, theme.borderPaint);
        canvas.drawText(label, left + 14, top + 18, theme.cardLabelPaint);
        float centerX = left + (width / 2f);
        canvas.drawText(value, centerX, top + 42, theme.cardValuePaint);
        canvas.drawText(unit, centerX, top + 58, theme.cardUnitPaint);
    }

    private void drawKeyValueTable(Canvas canvas, PdfTheme theme, float left, float top, float width, String[][] rows) {
        float right = left + width;
        float rowHeight = 30f;
        float bottom = top + (rows.length * rowHeight);
        canvas.drawRoundRect(left, top, right, bottom, 16, 16, theme.cardFillPaint);
        canvas.drawRoundRect(left, top, right, bottom, 16, 16, theme.borderPaint);

        for (int i = 0; i < rows.length; i++) {
            float rowTop = top + (i * rowHeight);
            float rowBottom = rowTop + rowHeight;
            if (i % 2 == 1) {
                canvas.drawRoundRect(left + 1, rowTop, right - 1, rowBottom, 0, 0, theme.altRowFillPaint);
            }
            if (i > 0) {
                canvas.drawLine(left + 12, rowTop, right - 12, rowTop, theme.dividerPaint);
            }
            canvas.drawText(rows[i][0], left + 16, rowTop + 19, theme.bodyPaint);
            canvas.drawText(rows[i][1], right - 16, rowTop + 19, theme.valuePaint);
        }
    }

    private void drawProgressTrack(Canvas canvas, PdfTheme theme, float left, float top, float width,
                                   String label, String value, float progress, int fillColor) {
        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fillColor);
        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(Color.rgb(220, 229, 239));

        canvas.drawText(label, left, top + 10, theme.bodyPaint);
        canvas.drawText(value, left + width, top + 10, theme.valuePaint);
        float barTop = top + 18;
        float barBottom = barTop + 10;
        canvas.drawRoundRect(left, barTop, left + width, barBottom, 8, 8, trackPaint);
        canvas.drawRoundRect(left, barTop, left + (width * progress), barBottom, 8, 8, fillPaint);
    }

    private void drawMacroBar(Canvas canvas, PdfTheme theme, float left, float top, float width,
                              String label, String details, double progress, int fillColor) {
        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(fillColor);
        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(Color.rgb(232, 242, 255));

        canvas.drawText(label, left, top + 12, theme.bodyPaint);
        canvas.drawText(details, left + width, top + 12, theme.valuePaint);
        float barTop = top + 18;
        float barBottom = barTop + 10;
        canvas.drawRoundRect(left, barTop, left + width, barBottom, 8, 8, trackPaint);
        canvas.drawRoundRect(left, barTop, left + (width * (float) progress), barBottom, 8, 8, fillPaint);
    }

    private void drawWeeklyChart(Canvas canvas, PdfTheme theme, float left, float top, float width, float height,
                                 double[] weeklyCalories) {
        float right = left + width;
        float bottom = top + height;
        canvas.drawRoundRect(left, top, right, bottom, 16, 16, theme.chartFillPaint);
        canvas.drawRoundRect(left, top, right, bottom, 16, 16, theme.borderPaint);

        String[] dayLabels = new String[]{"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
        double max = 1d;
        for (double entry : weeklyCalories) {
            if (entry > max) {
                max = entry;
            }
        }

        float slotWidth = width / dayLabels.length;
        for (int i = 0; i < dayLabels.length; i++) {
            float slotCenter = left + (slotWidth * i) + (slotWidth / 2f);
            float barHeight = (float) Math.max(10d, (weeklyCalories[i] / max) * 60d);
            float barLeft = slotCenter - 12;
            float barRight = slotCenter + 12;
            float barBottom = bottom - 22;
            float barTop = barBottom - barHeight;
            Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            barPaint.setColor(i == dayLabels.length - 1 ? Color.rgb(240, 93, 94) : Color.rgb(15, 139, 141));
            canvas.drawRoundRect(barLeft, barTop, barRight, barBottom, 10, 10, barPaint);
            canvas.drawText(dayLabels[i], slotCenter - 10, bottom - 6, theme.mutedPaint);
            canvas.drawText(format(weeklyCalories[i]), slotCenter - 10, barTop - 6, theme.mutedPaint);
        }
    }

    private void drawMealTableHeader(Canvas canvas, PdfTheme theme, float left, float top) {
        canvas.drawRoundRect(left, top, 559, top + 24, 10, 10, theme.sectionFillPaint);
        canvas.drawText("Meal", left + 10, top + 15, theme.tableHeaderTextPaint);
        canvas.drawText("Qty", 314, top + 15, theme.tableHeaderTextPaint);
        canvas.drawText("Kcal", 392, top + 15, theme.tableHeaderTextPaint);
        canvas.drawText("Protein / Carbs / Fats", 438, top + 15, theme.tableHeaderTextPaint);
    }

    private void drawMealRow(Canvas canvas, PdfTheme theme, float left, float top, int index, FoodLog foodLog) {
        float bottom = top + 28;
        if (index % 2 == 0) {
            canvas.drawRoundRect(left, top, 559, bottom, 8, 8, theme.cardFillPaint);
        } else {
            canvas.drawRoundRect(left, top, 559, bottom, 8, 8, theme.altRowFillPaint);
        }
        canvas.drawRoundRect(left, top, 559, bottom, 8, 8, theme.borderPaint);
        canvas.drawText(ellipsizeText(foodLog.getFoodName(), 22), left + 10, top + 18, theme.bodyPaint);
        canvas.drawText(format(foodLog.getQuantity()), 332, top + 18, theme.valuePaint);
        canvas.drawText(format(foodLog.getCalories()), 404, top + 18, theme.valuePaint);
        String macroText = "P " + format(foodLog.getProtein()) + "  C " + format(foodLog.getCarbs()) + "  F " + format(foodLog.getFats());
        canvas.drawText(macroText, 548, top + 18, theme.valuePaint);
    }

    private int drawWrappedText(Canvas canvas, Paint paint, String text, float x, float baselineY,
                                float maxWidth, int lineHeight) {
        String[] words = text.split(" ");
        StringBuilder lineBuilder = new StringBuilder();
        int lines = 0;
        float y = baselineY;

        for (String word : words) {
            String candidate = lineBuilder.length() == 0 ? word : lineBuilder + " " + word;
            if (paint.measureText(candidate) <= maxWidth) {
                lineBuilder.setLength(0);
                lineBuilder.append(candidate);
            } else {
                canvas.drawText(lineBuilder.toString(), x, y, paint);
                lines++;
                y += lineHeight;
                lineBuilder.setLength(0);
                lineBuilder.append(word);
            }
        }

        if (lineBuilder.length() > 0) {
            canvas.drawText(lineBuilder.toString(), x, y, paint);
            lines++;
        }
        return lines * lineHeight;
    }

    private String ellipsizeText(String text, int maxChars) {
        if (text == null) {
            return "";
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, Math.max(0, maxChars - 1)) + "...";
    }

    private List<String> buildInsightLines() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (FoodLog foodLog : AppPreferences.getFoodLogs(this)) {
            int currentCount = counts.containsKey(foodLog.getFoodName()) ? counts.get(foodLog.getFoodName()) : 0;
            counts.put(foodLog.getFoodName(), currentCount + 1);
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        List<String> insights = new ArrayList<>();
        if (entries.isEmpty()) {
            insights.add("No food data available yet.");
            insights.add("Save meals from Manual Entry, Label Scan, or Food Scan to build insights.");
            insights.add("Weekly chart and meal frequency trends will update automatically.");
            return insights;
        }

        insights.add(buildInsightSentence(entries, 0));
        insights.add(buildInsightSentence(entries, 1));
        insights.add(buildInsightSentence(entries, 2));
        return insights;
    }

    private String buildInsightSentence(List<Map.Entry<String, Integer>> entries, int index) {
        if (index >= entries.size()) {
            return "Add more saved meals to grow the report history.";
        }
        Map.Entry<String, Integer> entry = entries.get(index);
        String timesLabel = entry.getValue() == 1 ? "time" : "times";
        return entry.getKey() + " was saved " + entry.getValue() + " " + timesLabel + ".";
    }

    private void drawPdfFooter(PdfRenderState state, PdfTheme theme) {
        state.canvas.drawLine(36, 812, 559, 812, theme.dividerPaint);
        state.canvas.drawText("Calorie Tracker report  |  Page " + state.pageNumber,
                297.5f, 826, theme.footerPaint);
    }

    private double getMacroShare(int macroCalories, int totalMacroCalories) {
        if (totalMacroCalories <= 0) {
            return 0;
        }
        return (double) macroCalories / totalMacroCalories;
    }

    private List<FoodLog> getTodayFoodLogs() {
        List<FoodLog> foodLogs = AppPreferences.getFoodLogs(this);
        List<FoodLog> todayLogs = new ArrayList<>();
        for (FoodLog foodLog : foodLogs) {
            if (isRelativeDay(foodLog.getTimestamp(), 0)) {
                todayLogs.add(foodLog);
            }
        }
        return todayLogs;
    }

    private void loadTodaySummaryFromPreferences() {
        List<FoodLog> todayLogs = getTodayFoodLogs();

        if (todayLogs.isEmpty()) {
            currentFoodName = null;
            currentQuantity = 0;
            currentCalories = 0;
            currentProtein = 0;
            currentCarbs = 0;
            currentFats = 0;
            return;
        }

        currentFoodName = "Today summary";
        currentQuantity = todayLogs.size();
        currentCalories = 0;
        currentProtein = 0;
        currentCarbs = 0;
        currentFats = 0;
        for (FoodLog foodLog : todayLogs) {
            currentCalories += foodLog.getCalories();
            currentProtein += foodLog.getProtein();
            currentCarbs += foodLog.getCarbs();
            currentFats += foodLog.getFats();
        }
    }

    private double[] buildWeeklyCalories() {
        double[] weeklyCalories = new double[]{0, 0, 0, 0, 0, 0, 0};
        List<FoodLog> foodLogs = AppPreferences.getFoodLogs(this);
        for (FoodLog foodLog : foodLogs) {
            for (int offset = -6; offset <= 0; offset++) {
                if (isRelativeDay(foodLog.getTimestamp(), offset)) {
                    weeklyCalories[offset + 6] += foodLog.getCalories();
                    break;
                }
            }
        }
        return weeklyCalories;
    }

    private void applyInsights(TextView insightOneText, TextView insightTwoText, TextView insightThreeText) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (FoodLog foodLog : AppPreferences.getFoodLogs(this)) {
            int currentCount = counts.containsKey(foodLog.getFoodName()) ? counts.get(foodLog.getFoodName()) : 0;
            counts.put(foodLog.getFoodName(), currentCount + 1);
        }

        List<Map.Entry<String, Integer>> entries = new ArrayList<>(counts.entrySet());
        if (entries.isEmpty()) {
            insightOneText.setText(getString(R.string.report_no_data_insight_one));
            insightTwoText.setText(getString(R.string.report_no_data_insight_two));
            insightThreeText.setText(getString(R.string.report_no_data_insight_three));
            return;
        }

        insightOneText.setText(formatInsightEntry(1, entries, 0));
        insightTwoText.setText(formatInsightEntry(2, entries, 1));
        insightThreeText.setText(formatInsightEntry(3, entries, 2));
    }

    private String formatInsightEntry(int rank, List<Map.Entry<String, Integer>> entries, int index) {
        if (index >= entries.size()) {
            return getString(R.string.report_more_meals_insight, rank);
        }

        Map.Entry<String, Integer> entry = entries.get(index);
        String timesLabel = entry.getValue() == 1 ? "time" : "times";
        return getString(R.string.report_ranked_insight_format, rank, entry.getKey(), entry.getValue(), timesLabel);
    }

    private boolean isRelativeDay(long timestamp, int dayOffset) {
        Calendar target = Calendar.getInstance();
        target.add(Calendar.DAY_OF_YEAR, dayOffset);
        Calendar logCalendar = Calendar.getInstance();
        logCalendar.setTimeInMillis(timestamp);
        return target.get(Calendar.YEAR) == logCalendar.get(Calendar.YEAR)
                && target.get(Calendar.DAY_OF_YEAR) == logCalendar.get(Calendar.DAY_OF_YEAR);
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }

    private static class PdfRenderState {
        private PdfDocument.Page page;
        private Canvas canvas;
        private int pageNumber;
        private int y;
    }

    private static class PdfTheme {
        private Paint headerFillPaint;
        private Paint sectionFillPaint;
        private Paint cardFillPaint;
        private Paint altRowFillPaint;
        private Paint chartFillPaint;
        private Paint borderPaint;
        private Paint dividerPaint;
        private Paint titlePaint;
        private Paint subtitlePaint;
        private Paint sectionPaint;
        private Paint cardLabelPaint;
        private Paint cardValuePaint;
        private Paint cardUnitPaint;
        private Paint bodyPaint;
        private Paint mutedPaint;
        private Paint valuePaint;
        private Paint tableHeaderTextPaint;
        private Paint footerPaint;
    }
}
