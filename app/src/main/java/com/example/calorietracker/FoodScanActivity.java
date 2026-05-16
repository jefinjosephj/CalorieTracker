package com.example.calorietracker;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FoodScanActivity extends AppCompatActivity {

    private static final double MIN_DETECTION_CONFIDENCE = 0.35;

    private ImageView scannedMealPreview;
    private EditText scannedMealNameEditText;
    private EditText scannedMealQuantityEditText;
    private TextView scannedMealResultText;
    private String lastFoodName;
    private double lastQuantity;
    private double lastCalories;
    private double lastProtein;
    private double lastCarbs;
    private double lastFats;
    private byte[] selectedImageBytes;
    private byte[] retryImageBytes;
    private Uri pendingCameraUri;
    private final ExecutorService foodScanExecutor = Executors.newSingleThreadExecutor();

    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_food_scan);
        ScrollView foodScanScrollView = findViewById(R.id.foodScanRoot);
        FormUiHelper.applyKeyboardAwareInsets(foodScanScrollView);

        scannedMealPreview = findViewById(R.id.scannedMealPreview);
        scannedMealNameEditText = findViewById(R.id.scannedMealNameEditText);
        scannedMealQuantityEditText = findViewById(R.id.scannedMealQuantityEditText);
        scannedMealResultText = findViewById(R.id.scannedMealResultText);
        Button backButton = findViewById(R.id.backFromFoodScanButton);
        Button captureButton = findViewById(R.id.captureMealButton);
        Button uploadButton = findViewById(R.id.uploadMealButton);
        Button calculateButton = findViewById(R.id.calculateMealButton);
        Button saveButton = findViewById(R.id.saveMealScanButton);

        FormUiHelper.bindScrollOnFocus(foodScanScrollView, scannedMealNameEditText, scannedMealQuantityEditText);

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                this::handleCapturedPhoto
        );

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        processImageUri(uri, getString(R.string.food_scan_uploaded_message));
                    }
                }
        );

        backButton.setOnClickListener(v -> finish());
        captureButton.setOnClickListener(v -> openCameraForFoodScan());
        uploadButton.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        calculateButton.setOnClickListener(v -> calculateScannedMeal());
        saveButton.setOnClickListener(v -> saveScannedMeal());
    }

    private void openCameraForFoodScan() {
        try {
            pendingCameraUri = ScanImageHelper.createTempImageUri(this, "food_scan");
            cameraLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            scannedMealResultText.setText(getString(R.string.food_scan_image_read_failed));
        }
    }

    private void handleCapturedPhoto(Boolean success) {
        if (Boolean.TRUE.equals(success) && pendingCameraUri != null) {
            processImageUri(pendingCameraUri, getString(R.string.food_scan_captured_message));
            return;
        }
        scannedMealResultText.setText(getString(R.string.food_scan_image_read_failed));
    }

    private void processImageUri(Uri uri, String sourceMessage) {
        try {
            Bitmap sourceBitmap = ScanImageHelper.decodeScaledBitmap(this, uri, 1800);
            applySelectedBitmap(sourceBitmap, sourceMessage);
        } catch (IOException e) {
            Toast.makeText(this, getString(R.string.food_scan_image_read_failed), Toast.LENGTH_SHORT).show();
            scannedMealResultText.setText(getString(R.string.food_scan_image_read_failed));
        }
    }

    private void applySelectedBitmap(Bitmap bitmap, String sourceMessage) {
        scannedMealPreview.setImageBitmap(ScanImageHelper.createPreviewBitmap(bitmap));
        selectedImageBytes = ScanImageHelper.prepareFoodInferenceBytes(bitmap, false);
        retryImageBytes = ScanImageHelper.prepareFoodInferenceBytes(bitmap, true);
        analyzeFoodImage(sourceMessage);
    }

    private void analyzeFoodImage(String sourceMessage) {
        clearLastCalculation();
        scannedMealNameEditText.setError(null);
        if (selectedImageBytes == null || selectedImageBytes.length == 0) {
            scannedMealResultText.setText(getString(R.string.food_scan_image_required));
            return;
        }

        if (!HuggingFaceFoodScanService.isConfigured()) {
            scannedMealResultText.setText(getString(R.string.food_scan_config_missing));
            return;
        }

        scannedMealResultText.setText(getString(
                R.string.message_with_hint_format,
                sourceMessage,
                getString(R.string.food_scan_analyzing_message)
        ));
        foodScanExecutor.execute(() -> {
            try {
                HuggingFaceFoodScanService.PredictionResult result = predictFoodWithRetry();
                runOnUiThread(() -> applyPrediction(result));
            } catch (Exception e) {
                runOnUiThread(() -> showManualEntryFallback(
                        getString(R.string.food_scan_failed_message, e.getMessage())
                ));
            }
        });
    }

    private void applyPrediction(HuggingFaceFoodScanService.PredictionResult result) {
        String label = cleanPredictionLabel(result.getLabel());
        if (TextUtils.isEmpty(label)) {
            showManualEntryFallback(getString(R.string.food_scan_no_detection_message));
            return;
        }

        if (result.getConfidence() < MIN_DETECTION_CONFIDENCE) {
            String confidence = String.format(Locale.US, "%.0f%%", result.getConfidence() * 100);
            showManualEntryFallback(getString(R.string.food_scan_low_confidence_message, confidence));
            return;
        }

        if (!TextUtils.isEmpty(label) && TextUtils.isEmpty(scannedMealNameEditText.getText().toString().trim())) {
            scannedMealNameEditText.setText(label);
        } else if (!TextUtils.isEmpty(label)) {
            scannedMealNameEditText.setText(label);
        }
        scannedMealNameEditText.setSelection(scannedMealNameEditText.getText().length());
        scannedMealNameEditText.clearFocus();

        String confidence = String.format(Locale.US, "%.0f%%", result.getConfidence() * 100);
        scannedMealResultText.setText(getString(
                R.string.food_scan_detected_message,
                label,
                confidence
        ));
    }

    private void showManualEntryFallback(String reason) {
        clearLastCalculation();
        scannedMealNameEditText.setText("");
        scannedMealNameEditText.requestFocus();
        scannedMealResultText.setText(getString(
                R.string.message_with_hint_format,
                reason,
                getString(R.string.food_scan_manual_entry_prompt)
        ));
    }

    private HuggingFaceFoodScanService.PredictionResult predictFoodWithRetry() throws Exception {
        HuggingFaceFoodScanService.PredictionResult primaryResult =
                HuggingFaceFoodScanService.predictFood(selectedImageBytes);

        if (retryImageBytes == null || retryImageBytes.length == 0) {
            return primaryResult;
        }

        if (!shouldRetryPrediction(primaryResult)) {
            return primaryResult;
        }

        HuggingFaceFoodScanService.PredictionResult retryResult =
                HuggingFaceFoodScanService.predictFood(retryImageBytes);
        return retryResult.getConfidence() > primaryResult.getConfidence() ? retryResult : primaryResult;
    }

    private boolean shouldRetryPrediction(HuggingFaceFoodScanService.PredictionResult result) {
        return result == null
                || TextUtils.isEmpty(cleanPredictionLabel(result.getLabel()))
                || result.getConfidence() < 0.50;
    }

    private boolean calculateScannedMeal() {
        String foodName = scannedMealNameEditText.getText().toString().trim();
        if (TextUtils.isEmpty(foodName)) {
            scannedMealNameEditText.setError(getString(R.string.enter_food_name_from_photo));
            return false;
        }

        Double quantity = readPositiveNumber(scannedMealQuantityEditText, getString(R.string.enter_quantity_eaten));
        if (quantity == null) {
            return false;
        }

        NutritionInfo nutritionInfo = NutritionRepository.findFood(foodName);
        if (nutritionInfo == null) {
            scannedMealNameEditText.setError(getString(R.string.food_not_found));
            scannedMealResultText.setText(getString(
                    R.string.message_with_hint_format,
                    getString(R.string.food_scan_database_lookup_failed),
                    NutritionRepository.getSupportedFoodsHint()
            ));
            clearLastCalculation();
            return false;
        }

        double multiplier = quantity / 100.0;
        double calories = nutritionInfo.getCaloriesPer100g() * multiplier;
        double protein = nutritionInfo.getProteinPer100g() * multiplier;
        double carbs = nutritionInfo.getCarbsPer100g() * multiplier;
        double fats = nutritionInfo.getFatsPer100g() * multiplier;

        scannedMealResultText.setText(getString(
                R.string.food_scan_database_result_format,
                nutritionInfo.getDisplayName(),
                format(quantity),
                format(calories),
                format(protein),
                format(carbs),
                format(fats),
                getString(R.string.food_scan_database_source)
        ));

        lastFoodName = nutritionInfo.getDisplayName();
        lastQuantity = quantity;
        lastCalories = calories;
        lastProtein = protein;
        lastCarbs = carbs;
        lastFats = fats;
        return true;
    }

    private void saveScannedMeal() {
        if (lastFoodName == null || lastCalories <= 0) {
            if (!calculateScannedMeal()) {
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
                Toast.makeText(FoodScanActivity.this, R.string.food_scan_saved_message, Toast.LENGTH_SHORT).show();
                scannedMealNameEditText.setText("");
                scannedMealQuantityEditText.setText("");
                scannedMealResultText.setText(getString(R.string.food_scan_saved_followup));
                clearLastCalculation();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(FoodScanActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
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
            editText.setError(getString(R.string.enter_valid_number));
            return null;
        }
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }

    private String cleanPredictionLabel(String label) {
        if (label == null) {
            return "";
        }
        String primaryLabel = label.split("[,;/]")[0];
        String cleaned = primaryLabel.replace('_', ' ').trim();
        if (cleaned.isEmpty()) {
            return "";
        }
        String[] words = cleaned.split("\\s+");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(word.substring(0, 1).toUpperCase(Locale.US));
            if (word.length() > 1) {
                builder.append(word.substring(1).toLowerCase(Locale.US));
            }
        }
        return builder.toString();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        foodScanExecutor.shutdownNow();
    }
}
