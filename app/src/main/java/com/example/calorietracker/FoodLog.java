package com.example.calorietracker;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class FoodLog {

    private final String foodName;
    private final double quantity;
    private final double calories;
    private final double protein;
    private final double carbs;
    private final double fats;
    private final long timestamp;

    public FoodLog(String foodName,
                   double quantity,
                   double calories,
                   double protein,
                   double carbs,
                   double fats,
                   long timestamp) {
        this.foodName = foodName;
        this.quantity = quantity;
        this.calories = calories;
        this.protein = protein;
        this.carbs = carbs;
        this.fats = fats;
        this.timestamp = timestamp;
    }

    public String getFoodName() {
        return foodName;
    }

    public double getQuantity() {
        return quantity;
    }

    public double getCalories() {
        return calories;
    }

    public double getProtein() {
        return protein;
    }

    public double getCarbs() {
        return carbs;
    }

    public double getFats() {
        return fats;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public Map<String, Object> toFirestoreMap() {
        Map<String, Object> data = new HashMap<>();
        data.put("foodName", foodName);
        data.put("quantity", quantity);
        data.put("calories", calories);
        data.put("protein", protein);
        data.put("carbs", carbs);
        data.put("fats", fats);
        data.put("timestamp", timestamp);
        return data;
    }

    public static FoodLog fromFirestoreMap(Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        return new FoodLog(
                getString(data, "foodName"),
                getDouble(data, "quantity"),
                getDouble(data, "calories"),
                getDouble(data, "protein"),
                getDouble(data, "carbs"),
                getDouble(data, "fats"),
                getLong(data, "timestamp")
        );
    }

    public JSONObject toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("food_name", foodName);
        jsonObject.put("quantity", quantity);
        jsonObject.put("calories", calories);
        jsonObject.put("protein", protein);
        jsonObject.put("carbs", carbs);
        jsonObject.put("fats", fats);
        jsonObject.put("timestamp", timestamp);
        return jsonObject;
    }

    public static FoodLog fromJson(JSONObject jsonObject) {
        return new FoodLog(
                jsonObject.optString("food_name"),
                jsonObject.optDouble("quantity"),
                jsonObject.optDouble("calories"),
                jsonObject.optDouble("protein"),
                jsonObject.optDouble("carbs"),
                jsonObject.optDouble("fats"),
                jsonObject.optLong("timestamp")
        );
    }

    private static String getString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private static double getDouble(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value == null) {
            return 0;
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static long getLong(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null) {
            return 0;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }
}
