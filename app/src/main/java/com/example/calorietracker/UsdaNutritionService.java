package com.example.calorietracker;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class UsdaNutritionService {

    private static final String SEARCH_URL = "https://api.nal.usda.gov/fdc/v1/foods/search?api_key=";
    private static final String NUTRIENT_ENERGY = "1008";
    private static final String NUTRIENT_PROTEIN = "1003";
    private static final String NUTRIENT_CARBS = "1005";
    private static final String NUTRIENT_FAT = "1004";

    private UsdaNutritionService() {
    }

    public static boolean isConfigured() {
        return !BuildConfig.USDA_API_KEY.trim().isEmpty();
    }

    public static NutritionInfo searchFood(String query) throws IOException, JSONException {
        HttpURLConnection connection = null;
        try {
            URL url = new URL(SEARCH_URL + BuildConfig.USDA_API_KEY);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(30000);
            connection.setRequestProperty("Content-Type", "application/json");

            JSONObject requestBody = new JSONObject();
            requestBody.put("query", query);
            requestBody.put("pageSize", 5);
            requestBody.put("dataType", new JSONArray()
                    .put("Foundation")
                    .put("SR Legacy")
                    .put("Survey (FNDDS)")
                    .put("Branded"));

            try (OutputStream outputStream = connection.getOutputStream()) {
                outputStream.write(requestBody.toString().getBytes(StandardCharsets.UTF_8));
                outputStream.flush();
            }

            int responseCode = connection.getResponseCode();
            InputStream responseStream = responseCode >= 200 && responseCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            String responseBody = readFully(responseStream);

            if (responseCode < 200 || responseCode >= 300) {
                throw new IOException("USDA request failed: " + responseCode + " " + responseBody);
            }

            return parseBestMatch(responseBody);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static NutritionInfo parseBestMatch(String responseBody) throws JSONException, IOException {
        JSONObject root = new JSONObject(responseBody);
        JSONArray foods = root.optJSONArray("foods");
        if (foods == null || foods.length() == 0) {
            return null;
        }

        JSONObject food = foods.getJSONObject(0);
        String description = food.optString("description", "");
        JSONArray foodNutrients = food.optJSONArray("foodNutrients");

        double calories = extractNutrient(foodNutrients, NUTRIENT_ENERGY, "Energy");
        double protein = extractNutrient(foodNutrients, NUTRIENT_PROTEIN, "Protein");
        double carbs = extractNutrient(foodNutrients, NUTRIENT_CARBS, "Carbohydrate, by difference");
        double fats = extractNutrient(foodNutrients, NUTRIENT_FAT, "Total lipid (fat)");

        if (description.trim().isEmpty()) {
            throw new IOException("USDA returned a food without a description");
        }

        return new NutritionInfo(
                description,
                Math.max(0, calories),
                Math.max(0, protein),
                Math.max(0, carbs),
                Math.max(0, fats)
        );
    }

    private static double extractNutrient(JSONArray nutrients, String nutrientNumber, String nutrientName) {
        if (nutrients == null) {
            return 0;
        }

        for (int i = 0; i < nutrients.length(); i++) {
            JSONObject nutrient = nutrients.optJSONObject(i);
            if (nutrient == null) {
                continue;
            }

            String number = nutrient.optString("nutrientNumber", "");
            String name = nutrient.optString("nutrientName", "");
            if (nutrientNumber.equals(number) || nutrientName.equalsIgnoreCase(name)) {
                return nutrient.optDouble("value", 0);
            }
        }
        return 0;
    }

    private static String readFully(InputStream inputStream) throws IOException {
        if (inputStream == null) {
            return "";
        }

        try (InputStream stream = inputStream;
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[4096];
            int read;
            while ((read = stream.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            try {
                return buffer.toString(StandardCharsets.UTF_8.name());
            } catch (UnsupportedEncodingException exception) {
                throw new IllegalStateException("UTF-8 encoding is not supported on this device.", exception);
            }
        }
    }
}
