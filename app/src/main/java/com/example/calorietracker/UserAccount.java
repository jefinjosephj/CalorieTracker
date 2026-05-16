package com.example.calorietracker;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class UserAccount {

    private final String name;
    private final int age;
    private final String dob;
    private final String nationality;
    private final String gender;
    private final double weightKg;
    private final String username;
    private final String email;
    private final String password;
    private final int calorieGoal;

    public UserAccount(String name,
                       int age,
                       String dob,
                       String nationality,
                       String gender,
                       double weightKg,
                       String username,
                       String email,
                       String password,
                       int calorieGoal) {
        this.name = name;
        this.age = age;
        this.dob = dob;
        this.nationality = nationality;
        this.gender = gender;
        this.weightKg = weightKg;
        this.username = username;
        this.email = email;
        this.password = password;
        this.calorieGoal = calorieGoal;
    }

    public String getName() {
        return name;
    }

    public int getAge() {
        return age;
    }

    public String getDob() {
        return dob;
    }

    public String getNationality() {
        return nationality;
    }

    public String getGender() {
        return gender;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public int getCalorieGoal() {
        return calorieGoal;
    }

    public int getDailyProteinTarget() {
        if (weightKg <= 0) {
            return 0;
        }

        double multiplier;
        String normalizedGender = gender == null ? "" : gender.trim().toLowerCase(Locale.ROOT);
        if ("male".equals(normalizedGender)) {
            multiplier = 0.9;
        } else if ("female".equals(normalizedGender)) {
            multiplier = 0.8;
        } else {
            multiplier = 0.85;
        }

        double rawTarget = Math.max(30.0, weightKg * multiplier);
        return (int) (Math.round(rawTarget / 5.0) * 5);
    }

    public UserAccount withPassword(String updatedPassword) {
        return new UserAccount(
                name,
                age,
                dob,
                nationality,
                gender,
                weightKg,
                username,
                email,
                updatedPassword,
                calorieGoal
        );
    }

    public Map<String, Object> toFirestoreMap() {
        Map<String, Object> data = new HashMap<>();
        data.put("name", name);
        data.put("age", age);
        data.put("dob", dob);
        data.put("nationality", nationality);
        data.put("gender", gender);
        data.put("weightKg", weightKg);
        data.put("username", username);
        data.put("username_lower", username == null ? "" : username.toLowerCase(Locale.US));
        data.put("email", email);
        data.put("calorieGoal", calorieGoal);
        return data;
    }

    public static UserAccount fromFirestoreMap(Map<String, Object> data) {
        if (data == null) {
            return null;
        }
        return new UserAccount(
                getString(data, "name"),
                getInt(data, "age", 0),
                getString(data, "dob"),
                getString(data, "nationality"),
                getString(data, "gender"),
                getDouble(data, "weightKg", 0d),
                getString(data, "username"),
                getString(data, "email"),
                "",
                getInt(data, "calorieGoal", 2000)
        );
    }

    public JSONObject toJson() throws JSONException {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("name", name);
        jsonObject.put("age", age);
        jsonObject.put("dob", dob);
        jsonObject.put("nationality", nationality);
        jsonObject.put("gender", gender);
        jsonObject.put("weight_kg", weightKg);
        jsonObject.put("username", username);
        jsonObject.put("email", email);
        jsonObject.put("password", password);
        jsonObject.put("calorie_goal", calorieGoal);
        return jsonObject;
    }

    public static UserAccount fromJson(JSONObject jsonObject) throws JSONException {
        return new UserAccount(
                jsonObject.optString("name"),
                jsonObject.optInt("age"),
                jsonObject.optString("dob"),
                jsonObject.optString("nationality"),
                jsonObject.optString("gender"),
                jsonObject.optDouble("weight_kg", 0),
                jsonObject.optString("username"),
                jsonObject.optString("email"),
                jsonObject.optString("password"),
                jsonObject.optInt("calorie_goal", 2000)
        );
    }

    private static String getString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private static int getInt(Map<String, Object> data, String key, int fallback) {
        Object value = data.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double getDouble(Map<String, Object> data, String key, double fallback) {
        Object value = data.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
