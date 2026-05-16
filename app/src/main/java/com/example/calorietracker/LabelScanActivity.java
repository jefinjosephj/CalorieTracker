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

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LabelScanActivity extends AppCompatActivity {

    private static final Pattern CALORIES_FALLBACK_PATTERN = Pattern.compile("(?i)(energy|calories?|kcal)[^\\d]{0,40}(\\d+(?:[\\.,]\\d+)?)");
    private static final Pattern PROTEIN_FALLBACK_PATTERN = Pattern.compile("(?i)(protein|protien|proteln)[^\\d]{0,40}(\\d+(?:[\\.,]\\d+)?)");
    private static final Pattern CARBS_FALLBACK_PATTERN = Pattern.compile("(?i)(carbohydrate|carbohydrates|carbs|carbo)[^\\d]{0,40}(\\d+(?:[\\.,]\\d+)?)");
    private static final Pattern FATS_FALLBACK_PATTERN = Pattern.compile("(?i)(total fat|fat|fats)[^\\d]{0,40}(\\d+(?:[\\.,]\\d+)?)");
    private static final Pattern CALORIE_VALUE_PATTERN = Pattern.compile("(\\d+(?:[\\.,]\\d+)?)\\s*(kcal|cal)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern GRAM_VALUE_PATTERN = Pattern.compile("(\\d+(?:[\\.,]\\d+)?)\\s*(g|gm|grams?)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern GENERIC_NUMBER_PATTERN = Pattern.compile("(\\d+(?:[\\.,]\\d+)?)");
    private static final Pattern PERCENT_PATTERN = Pattern.compile("\\d+(?:[\\.,]\\d+)?\\s*%");

    private ImageView scannedFoodPreview;
    private EditText scannedFoodNameEditText;
    private EditText scannedQuantityEditText;
    private TextView scannedResultText;
    private String lastFoodName;
    private double lastQuantity;
    private double lastCalories;
    private double lastProtein;
    private double lastCarbs;
    private double lastFats;
    private String detectedRawText;
    private NutritionSnapshot detectedNutritionSnapshot;
    private Uri pendingCameraUri;

    private ActivityResultLauncher<Uri> cameraLauncher;
    private ActivityResultLauncher<String> galleryLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_label_scan);
        ScrollView labelScanScrollView = findViewById(R.id.labelScanRoot);
        FormUiHelper.applyKeyboardAwareInsets(labelScanScrollView);

        scannedFoodPreview = findViewById(R.id.scannedFoodPreview);
        scannedFoodNameEditText = findViewById(R.id.scannedFoodNameEditText);
        scannedQuantityEditText = findViewById(R.id.scannedQuantityEditText);
        scannedResultText = findViewById(R.id.scannedResultText);
        Button backButton = findViewById(R.id.backFromLabelScanButton);
        Button captureButton = findViewById(R.id.captureLabelButton);
        Button uploadButton = findViewById(R.id.uploadLabelButton);
        Button calculateButton = findViewById(R.id.calculateScannedButton);
        Button saveButton = findViewById(R.id.useScannedResultButton);

        FormUiHelper.bindScrollOnFocus(labelScanScrollView, scannedFoodNameEditText, scannedQuantityEditText);

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                this::handleCapturedPhoto
        );

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        processImageUri(uri, getString(R.string.scan_uploaded_message));
                    }
                }
        );

        backButton.setOnClickListener(v -> finish());
        captureButton.setOnClickListener(v -> openCameraForLabelScan());
        uploadButton.setOnClickListener(v -> galleryLauncher.launch("image/*"));
        calculateButton.setOnClickListener(v -> calculateScannedFood());
        saveButton.setOnClickListener(v -> saveScannedFood());
    }

    private void openCameraForLabelScan() {
        try {
            pendingCameraUri = ScanImageHelper.createTempImageUri(this, "label_scan");
            cameraLauncher.launch(pendingCameraUri);
        } catch (IOException e) {
            scannedResultText.setText(getString(R.string.scan_processing_failed));
        }
    }

    private void handleCapturedPhoto(Boolean success) {
        if (Boolean.TRUE.equals(success) && pendingCameraUri != null) {
            processImageUri(pendingCameraUri, getString(R.string.scan_captured_message));
            return;
        }
        scannedResultText.setText(getString(R.string.scan_processing_failed));
    }

    private void processImageUri(Uri uri, String loadingMessage) {
        try {
            Bitmap sourceBitmap = ScanImageHelper.decodeScaledBitmap(this, uri, 1800);
            scannedFoodPreview.setImageBitmap(ScanImageHelper.createPreviewBitmap(sourceBitmap));
            processBitmap(sourceBitmap, loadingMessage);
        } catch (IOException e) {
            scannedResultText.setText(getString(R.string.scan_processing_failed));
        }
    }

    private void processBitmap(Bitmap bitmap, String loadingMessage) {
        Bitmap enhancedBitmap = ScanImageHelper.prepareLabelBitmap(bitmap);
        recognizeLabelText(enhancedBitmap, bitmap, loadingMessage);
    }

    private void recognizeLabelText(Bitmap primaryBitmap, Bitmap fallbackBitmap, String loadingMessage) {
        scannedResultText.setText(loadingMessage);
        runOcrPass(primaryBitmap, fallbackBitmap);
    }

    private void runOcrPass(Bitmap bitmap, Bitmap fallbackBitmap) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener(text -> {
                    boolean applied = applyRecognizedText(text);
                    if (!applied && fallbackBitmap != null) {
                        runOcrPass(fallbackBitmap, null);
                    } else if (!applied) {
                        scannedResultText.setText(getString(R.string.scan_text_not_found));
                    }
                })
                .addOnFailureListener(e -> {
                    if (fallbackBitmap != null) {
                        runOcrPass(fallbackBitmap, null);
                    } else {
                        scannedResultText.setText(getString(R.string.scan_processing_failed));
                    }
                });
    }

    private boolean applyRecognizedText(Text text) {
        detectedRawText = text.getText();
        detectedNutritionSnapshot = parseNutritionSnapshot(detectedRawText);

        if (detectedNutritionSnapshot == null) {
            return false;
        }

        if (!TextUtils.isEmpty(detectedNutritionSnapshot.foodName)) {
            scannedFoodNameEditText.setText(detectedNutritionSnapshot.foodName);
        }

        scannedResultText.setText(getString(
                R.string.scan_detected_summary_format,
                getString(R.string.scan_detected_heading),
                displayText(detectedNutritionSnapshot.foodName),
                displayValue(detectedNutritionSnapshot.caloriesPer100g, "kcal"),
                displayValue(detectedNutritionSnapshot.proteinPer100g, "g"),
                displayValue(detectedNutritionSnapshot.carbsPer100g, "g"),
                displayValue(detectedNutritionSnapshot.fatsPer100g, "g"),
                getString(R.string.scan_detected_followup)
        ));
        return true;
    }

    private boolean calculateScannedFood() {
        String foodName = scannedFoodNameEditText.getText().toString().trim();
        if (TextUtils.isEmpty(foodName)) {
            scannedFoodNameEditText.setError(getString(R.string.enter_detected_food_name));
            return false;
        }

        Double quantity = readPositiveNumber(scannedQuantityEditText, getString(R.string.enter_quantity_from_scan));
        if (quantity == null) {
            return false;
        }

        if (detectedNutritionSnapshot != null && detectedNutritionSnapshot.hasNutritionValues()) {
            applyCalculatedNutrition(foodName, quantity,
                    detectedNutritionSnapshot.caloriesPer100g,
                    detectedNutritionSnapshot.proteinPer100g,
                    detectedNutritionSnapshot.carbsPer100g,
                    detectedNutritionSnapshot.fatsPer100g,
                    true);
            return true;
        }

        NutritionInfo nutritionInfo = NutritionRepository.findFood(foodName);
        if (nutritionInfo == null) {
            scannedFoodNameEditText.setError(getString(R.string.food_not_found));
            scannedResultText.setText(getString(
                    R.string.message_with_hint_format,
                    getString(R.string.food_not_found),
                    NutritionRepository.getSupportedFoodsHint()
            ));
            clearLastCalculation();
            return false;
        }

        applyCalculatedNutrition(nutritionInfo.getDisplayName(), quantity,
                nutritionInfo.getCaloriesPer100g(),
                nutritionInfo.getProteinPer100g(),
                nutritionInfo.getCarbsPer100g(),
                nutritionInfo.getFatsPer100g(),
                false);
        return true;
    }

    private void applyCalculatedNutrition(String foodName,
                                          double quantity,
                                          double caloriesPer100g,
                                          double proteinPer100g,
                                          double carbsPer100g,
                                          double fatsPer100g,
                                          boolean fromOcr) {
        double multiplier = quantity / 100.0;
        double calories = Math.max(0, caloriesPer100g) * multiplier;
        double protein = Math.max(0, proteinPer100g) * multiplier;
        double carbs = Math.max(0, carbsPer100g) * multiplier;
        double fats = Math.max(0, fatsPer100g) * multiplier;

        StringBuilder builder = new StringBuilder();
        builder.append(foodName)
                .append("\nQuantity: ").append(format(quantity)).append(" g")
                .append("\nCalories: ").append(format(calories)).append(" kcal")
                .append("\nProtein: ").append(format(protein)).append(" g")
                .append("\nCarbs: ").append(format(carbs)).append(" g")
                .append("\nFats: ").append(format(fats)).append(" g");
        if (fromOcr) {
            builder.append("\n\n").append(getString(R.string.scan_ocr_source_note));
        }
        scannedResultText.setText(builder.toString());

        lastFoodName = foodName;
        lastQuantity = quantity;
        lastCalories = calories;
        lastProtein = protein;
        lastCarbs = carbs;
        lastFats = fats;
    }

    private void saveScannedFood() {
        if (lastFoodName == null || lastCalories <= 0) {
            if (!calculateScannedFood()) {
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
                Toast.makeText(LabelScanActivity.this, R.string.scan_saved_message, Toast.LENGTH_SHORT).show();
                scannedFoodNameEditText.setText("");
                scannedQuantityEditText.setText("");
                scannedResultText.setText(getString(R.string.scan_saved_followup));
                detectedRawText = null;
                detectedNutritionSnapshot = null;
                clearLastCalculation();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(LabelScanActivity.this, message, Toast.LENGTH_SHORT).show();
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

    private NutritionSnapshot parseNutritionSnapshot(String rawText) {
        if (TextUtils.isEmpty(rawText)) {
            return null;
        }

        List<String> lines = buildNormalizedLines(rawText);
        NutritionSnapshot snapshot = new NutritionSnapshot();
        snapshot.foodName = detectProductName(lines);
        snapshot.caloriesPer100g = extractCalories(lines, rawText);
        snapshot.proteinPer100g = extractMacro(lines, rawText,
                new String[]{"protein", "protien", "proteln"}, PROTEIN_FALLBACK_PATTERN);
        snapshot.carbsPer100g = extractMacro(lines, rawText,
                new String[]{"carbohydrate", "carbohydrates", "carbs", "carbo"}, CARBS_FALLBACK_PATTERN);
        snapshot.fatsPer100g = extractMacro(lines, rawText,
                new String[]{"total fat", "fat", "fats"}, FATS_FALLBACK_PATTERN);

        if (!snapshot.hasNutritionValues() && TextUtils.isEmpty(snapshot.foodName)) {
            return null;
        }
        return snapshot;
    }

    private List<String> buildNormalizedLines(String rawText) {
        String[] rawLines = rawText.split("\\r?\\n");
        List<String> lines = new ArrayList<>();
        for (String rawLine : rawLines) {
            String cleaned = normalizeWhitespace(rawLine);
            if (cleaned.length() < 3) {
                continue;
            }
            lines.add(cleaned);
        }
        return lines;
    }

    private String detectProductName(List<String> lines) {
        for (String cleaned : lines) {
            String lower = cleaned.toLowerCase(Locale.US);
            if (lower.contains("nutrition") || lower.contains("ingredient")
                    || lower.contains("protein") || lower.contains("carbo")
                    || lower.contains("fat") || lower.contains("energy")
                    || lower.contains("kcal") || lower.contains("serving")) {
                continue;
            }
            if (cleaned.matches(".*\\d.*")) {
                continue;
            }
            return cleaned;
        }
        return "";
    }

    private double extractCalories(List<String> lines, String rawText) {
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (!containsAnyKeyword(line, "energy", "calorie", "calories", "kcal")) {
                continue;
            }
            double sameLineValue = extractPreferredValue(line, CALORIE_VALUE_PATTERN, false);
            if (sameLineValue >= 0) {
                return sameLineValue;
            }
            double adjacentValue = extractAdjacentValue(lines, index, CALORIE_VALUE_PATTERN, false);
            if (adjacentValue >= 0) {
                return adjacentValue;
            }
        }
        return extractFallbackValue(rawText, CALORIES_FALLBACK_PATTERN);
    }

    private double extractMacro(List<String> lines, String rawText, String[] keywords, Pattern fallbackPattern) {
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (!containsAnyKeyword(line, keywords)) {
                continue;
            }
            double sameLineValue = extractPreferredValue(line, GRAM_VALUE_PATTERN, true);
            if (sameLineValue >= 0) {
                return sameLineValue;
            }
            double adjacentValue = extractAdjacentValue(lines, index, GRAM_VALUE_PATTERN, true);
            if (adjacentValue >= 0) {
                return adjacentValue;
            }
        }
        return extractFallbackValue(rawText, fallbackPattern);
    }

    private double extractAdjacentValue(List<String> lines, int index, Pattern preferredPattern, boolean ignorePercents) {
        if (index + 1 < lines.size()) {
            double nextValue = extractPreferredValue(lines.get(index + 1), preferredPattern, ignorePercents);
            if (nextValue >= 0) {
                return nextValue;
            }
        }
        if (index > 0) {
            double previousValue = extractPreferredValue(lines.get(index - 1), preferredPattern, ignorePercents);
            if (previousValue >= 0) {
                return previousValue;
            }
        }
        return -1;
    }

    private double extractPreferredValue(String line, Pattern preferredPattern, boolean ignorePercents) {
        Matcher preferredMatcher = preferredPattern.matcher(line);
        double lastMatch = -1;
        while (preferredMatcher.find()) {
            lastMatch = parseValue(preferredMatcher.group(1));
        }
        if (lastMatch >= 0) {
            return lastMatch;
        }

        String candidate = ignorePercents ? PERCENT_PATTERN.matcher(line).replaceAll(" ") : line;
        Matcher genericMatcher = GENERIC_NUMBER_PATTERN.matcher(candidate);
        double genericMatch = -1;
        while (genericMatcher.find()) {
            genericMatch = parseValue(genericMatcher.group(1));
        }
        return genericMatch;
    }

    private double extractFallbackValue(String text, Pattern pattern) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return parseValue(matcher.group(2));
        }
        return -1;
    }

    private boolean containsAnyKeyword(String line, String... keywords) {
        String lowerLine = line.toLowerCase(Locale.US);
        for (String keyword : keywords) {
            if (lowerLine.contains(keyword.toLowerCase(Locale.US))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeWhitespace(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private double parseValue(String valueText) {
        if (TextUtils.isEmpty(valueText)) {
            return -1;
        }
        try {
            return Double.parseDouble(valueText.replace(',', '.'));
        } catch (NumberFormatException ignored) {
            return -1;
        }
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

    private String displayText(String value) {
        return TextUtils.isEmpty(value) ? getString(R.string.not_available_short) : value;
    }

    private String displayValue(double value, String suffix) {
        return value >= 0 ? format(value) + " " + suffix : getString(R.string.not_available_short);
    }

    private String format(double value) {
        if (value == Math.floor(value)) {
            return String.valueOf((int) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }

    private static class NutritionSnapshot {
        String foodName;
        double caloriesPer100g = -1;
        double proteinPer100g = -1;
        double carbsPer100g = -1;
        double fatsPer100g = -1;

        boolean hasNutritionValues() {
            return caloriesPer100g >= 0 || proteinPer100g >= 0 || carbsPer100g >= 0 || fatsPer100g >= 0;
        }
    }
}
