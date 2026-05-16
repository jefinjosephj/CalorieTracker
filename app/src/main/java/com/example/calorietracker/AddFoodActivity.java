package com.example.calorietracker;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddFoodActivity extends AppCompatActivity {

    private EditText foodNameEditText;
    private EditText quantityEditText;
    private TextView nutritionResultText;
    private Button viewStatisticsButton;
    private String lastFoodName;
    private double lastQuantity;
    private double lastCalories;
    private double lastProtein;
    private double lastCarbs;
    private double lastFats;
    private final ExecutorService nutritionExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_food);
        ScrollView addFoodScrollView = findViewById(R.id.addFoodRoot);
        FormUiHelper.applyKeyboardAwareInsets(addFoodScrollView);

        foodNameEditText = findViewById(R.id.foodNameEditText);
        quantityEditText = findViewById(R.id.quantityEditText);
        nutritionResultText = findViewById(R.id.nutritionResultText);
        viewStatisticsButton = findViewById(R.id.viewStatisticsButton);
        Button calculateNutritionButton = findViewById(R.id.calculateNutritionButton);
        Button scanLabelButton = findViewById(R.id.scanLabelButton);
        Button openFoodScanButton = findViewById(R.id.openFoodScanButton);
        Button saveFoodButton = findViewById(R.id.saveFoodButton);
        Button backButton = findViewById(R.id.backFromAddFoodButton);
        Button quickAddAppleButton = findViewById(R.id.quickAddAppleButton);
        Button quickAddBananaButton = findViewById(R.id.quickAddBananaButton);
        Button quickAddEggButton = findViewById(R.id.quickAddEggButton);
        Button quickAddChickenButton = findViewById(R.id.quickAddChickenButton);
        Button quickAddRiceButton = findViewById(R.id.quickAddRiceButton);
        Button quickAddBreadButton = findViewById(R.id.quickAddBreadButton);

        FormUiHelper.bindScrollOnFocus(addFoodScrollView, foodNameEditText, quantityEditText);

        backButton.setOnClickListener(v -> finish());
        calculateNutritionButton.setOnClickListener(v -> calculateNutrition());
        viewStatisticsButton.setOnClickListener(v -> openStatisticsReport());
        scanLabelButton.setOnClickListener(v ->
                startActivity(new Intent(this, LabelScanActivity.class)));
        openFoodScanButton.setOnClickListener(v ->
                startActivity(new Intent(this, FoodScanActivity.class)));
        saveFoodButton.setOnClickListener(v -> saveFoodLog());

        configureQuickAddButton(quickAddAppleButton, getString(R.string.quick_add_apple));
        configureQuickAddButton(quickAddBananaButton, getString(R.string.quick_add_banana));
        configureQuickAddButton(quickAddEggButton, getString(R.string.quick_add_egg));
        configureQuickAddButton(quickAddChickenButton, getString(R.string.quick_add_chicken));
        configureQuickAddButton(quickAddRiceButton, getString(R.string.quick_add_rice));
        configureQuickAddButton(quickAddBreadButton, getString(R.string.quick_add_bread));
    }

    private void configureQuickAddButton(Button button, String foodName) {
        button.setOnClickListener(v -> {
            foodNameEditText.setText(foodName);
            quantityEditText.setText(getString(R.string.quick_add_default_quantity));
            calculateNutrition();
        });
    }

    private boolean calculateNutrition() {
        String foodName = foodNameEditText.getText().toString().trim();

        if (TextUtils.isEmpty(foodName)) {
            foodNameEditText.setError("Enter food name");
            return false;
        }

        Double quantity = readPositiveNumber(quantityEditText, "Enter quantity eaten");
        if (quantity == null) {
            return false;
        }

        viewStatisticsButton.setVisibility(View.GONE);
        clearLastCalculation();
        nutritionResultText.setText(getString(R.string.manual_entry_loading));

        if (UsdaNutritionService.isConfigured()) {
            nutritionExecutor.execute(() -> fetchNutritionFromUsda(foodName, quantity));
        } else {
            applyNutritionFromLocalFallback(foodName, quantity, false);
        }
        return true;
    }

    private void fetchNutritionFromUsda(String foodName, double quantity) {
        try {
            NutritionInfo nutritionInfo = UsdaNutritionService.searchFood(foodName);
            runOnUiThread(() -> {
                if (nutritionInfo != null) {
                    applyNutritionInfo(nutritionInfo, quantity, true);
                } else {
                    applyNutritionFromLocalFallback(foodName, quantity, true);
                }
            });
        } catch (Exception e) {
            runOnUiThread(() -> applyNutritionFromLocalFallback(foodName, quantity, true));
        }
    }

    private void applyNutritionFromLocalFallback(String foodName, double quantity, boolean apiAttempted) {
        NutritionInfo nutritionInfo = NutritionRepository.findFood(foodName);
        if (nutritionInfo == null) {
            foodNameEditText.setError(getString(R.string.food_not_found));
            String message = apiAttempted
                    ? getString(R.string.manual_entry_api_fallback_failed)
                    : getString(R.string.food_not_found);
            nutritionResultText.setText(getString(
                    R.string.message_with_hint_format,
                    message,
                    NutritionRepository.getSupportedFoodsHint()
            ));
            viewStatisticsButton.setVisibility(View.GONE);
            clearLastCalculation();
            return;
        }
        applyNutritionInfo(nutritionInfo, quantity, false);
    }

    private void applyNutritionInfo(NutritionInfo nutritionInfo, double quantity, boolean fromApi) {
        double multiplier = quantity / 100.0;
        double calories = nutritionInfo.getCaloriesPer100g() * multiplier;
        double protein = nutritionInfo.getProteinPer100g() * multiplier;
        double carbs = nutritionInfo.getCarbsPer100g() * multiplier;
        double fats = nutritionInfo.getFatsPer100g() * multiplier;

        String result = getString(
                R.string.nutrition_result_format,
                nutritionInfo.getDisplayName(),
                format(quantity),
                format(calories),
                format(protein),
                format(carbs),
                format(fats)
        );
        if (fromApi) {
            result = getString(R.string.nutrition_result_with_source_format, result,
                    getString(R.string.manual_entry_api_source));
        }
        nutritionResultText.setText(result);

        lastFoodName = nutritionInfo.getDisplayName();
        lastQuantity = quantity;
        lastCalories = calories;
        lastProtein = protein;
        lastCarbs = carbs;
        lastFats = fats;
        viewStatisticsButton.setVisibility(View.VISIBLE);
    }

    private void saveFoodLog() {
        if (lastFoodName == null || lastCalories <= 0) {
            boolean calculated = calculateNutrition();
            if (!calculated) {
                return;
            }
        }

        FoodLog foodLog = new FoodLog(
                lastFoodName,
                lastQuantity,
                lastCalories,
                lastProtein,
                lastCarbs,
                lastFats,
                System.currentTimeMillis()
        );
        FirebaseSyncManager.addFoodLog(this, foodLog, new FirebaseSyncManager.CompletionCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(AddFoodActivity.this, R.string.food_log_saved_message, Toast.LENGTH_SHORT).show();
                clearAfterSave();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(AddFoodActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openStatisticsReport() {
        if (lastFoodName == null || lastCalories <= 0) {
            Toast.makeText(this, R.string.calculate_nutrition_first, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, ReportActivity.class);
        intent.putExtra("food_name", lastFoodName);
        intent.putExtra("quantity", lastQuantity);
        intent.putExtra("calories", lastCalories);
        intent.putExtra("protein", lastProtein);
        intent.putExtra("carbs", lastCarbs);
        intent.putExtra("fats", lastFats);
        startActivity(intent);
    }

    private void clearAfterSave() {
        foodNameEditText.setText("");
        quantityEditText.setText("");
        nutritionResultText.setText(getString(R.string.food_log_saved_followup));
        viewStatisticsButton.setVisibility(View.GONE);
        clearLastCalculation();
    }

    private void clearLastCalculation() {
        lastFoodName = null;
        lastQuantity = 0;
        lastCalories = 0;
        lastProtein = 0;
        lastCarbs = 0;
        lastFats = 0;
    }

    private Double readPositiveNumber(EditText editText, String errorMessage) {
        String text = editText.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            editText.setError(errorMessage);
            return null;
        }

        try {
            double value = Double.parseDouble(text);
            if (value <= 0) {
                editText.setError(errorMessage);
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            editText.setError("Enter a valid number");
            return null;
        }
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }

        return String.format(Locale.US, "%.1f", value);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        nutritionExecutor.shutdownNow();
    }
}
