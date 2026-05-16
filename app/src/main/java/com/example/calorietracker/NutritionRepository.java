package com.example.calorietracker;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class NutritionRepository {

    private static final Map<String, NutritionInfo> FOOD_MAP = new HashMap<>();

    static {
        register(new NutritionInfo("Apple", 52, 0.3, 14.0, 0.2), "apple");
        register(new NutritionInfo("Banana", 89, 1.1, 22.8, 0.3), "banana");
        register(new NutritionInfo("Egg", 155, 13.0, 1.1, 11.0), "egg", "boiled egg");
        register(new NutritionInfo("Chicken Breast", 165, 31.0, 0.0, 3.6), "chicken breast", "chicken");
        register(new NutritionInfo("Rice", 130, 2.7, 28.0, 0.3), "rice", "white rice");
        register(new NutritionInfo("Bread Slice", 265, 9.0, 49.0, 3.2), "bread", "bread slice");
        register(new NutritionInfo("Oats", 389, 16.9, 66.3, 6.9), "oats", "oatmeal");
        register(new NutritionInfo("Milk", 61, 3.2, 4.8, 3.3), "milk");
        register(new NutritionInfo("Paneer", 265, 18.0, 3.0, 20.0), "paneer");
        register(new NutritionInfo("Chapati", 297, 9.1, 46.0, 7.0), "chapati", "roti");
        register(new NutritionInfo("Idli", 146, 4.5, 29.0, 0.7), "idli");
        register(new NutritionInfo("Dosa", 184, 4.5, 31.0, 4.0), "dosa");
        register(new NutritionInfo("Puttu", 180, 4.0, 38.0, 1.0), "puttu");
        register(new NutritionInfo("Appam", 188, 4.2, 36.0, 2.5), "appam");
        register(new NutritionInfo("Dal", 116, 9.0, 20.0, 0.4), "dal", "lentils");
        register(new NutritionInfo("Fish Curry", 150, 18.0, 4.0, 7.0), "fish curry");
        register(new NutritionInfo("Curd Rice", 128, 3.4, 18.0, 4.8), "curd rice");
        register(new NutritionInfo("Biryani", 222, 8.8, 26.0, 8.0), "biryani");
        register(new NutritionInfo("Pizza", 266, 11.0, 33.0, 10.0), "pizza", "margherita pizza", "pepperoni pizza");
        register(new NutritionInfo("Burger", 295, 17.0, 30.0, 13.0), "burger", "hamburger", "cheeseburger");
        register(new NutritionInfo("French Fries", 312, 3.4, 41.0, 15.0), "french fries", "fries");
        register(new NutritionInfo("Sandwich", 250, 10.0, 28.0, 10.0), "sandwich", "veg sandwich", "vegetable sandwich");
        register(new NutritionInfo("Noodles", 138, 4.5, 25.0, 2.1), "noodles", "hakka noodles");
        register(new NutritionInfo("Pasta", 131, 5.0, 25.0, 1.1), "pasta", "macaroni");
        register(new NutritionInfo("Fried Rice", 163, 3.3, 27.0, 4.5), "fried rice");
        register(new NutritionInfo("Lemon Rice", 181, 3.1, 33.0, 4.2), "lemon rice", "chitranna", "chitrana");
        register(new NutritionInfo("Puliyogare", 186, 3.4, 34.0, 4.1), "puliyogare", "tamarind rice");
        register(new NutritionInfo("Samosa", 262, 4.5, 32.0, 12.0), "samosa");
        register(new NutritionInfo("Ice Cream", 207, 3.5, 24.0, 11.0), "ice cream", "vanilla ice cream");
        register(new NutritionInfo("Cupcake", 305, 3.6, 42.0, 14.0), "cupcake", "cup cake");
        register(new NutritionInfo("Donut", 452, 4.9, 51.0, 25.0), "donut", "doughnut");
        register(new NutritionInfo("Salad", 33, 1.7, 6.0, 0.2), "salad", "vegetable salad");
        register(new NutritionInfo("Potato", 77, 2.0, 17.0, 0.1), "potato", "boiled potato");
    }

    private NutritionRepository() {
    }

    private static void register(NutritionInfo info, String... aliases) {
        for (String alias : aliases) {
            FOOD_MAP.put(normalize(alias), info);
        }
    }

    public static NutritionInfo findFood(String foodName) {
        if (foodName == null) {
            return null;
        }

        NutritionInfo direct = FOOD_MAP.get(normalize(foodName));
        if (direct != null) {
            return direct;
        }

        String normalizedQuery = normalize(foodName);
        for (Map.Entry<String, NutritionInfo> entry : FOOD_MAP.entrySet()) {
            if (entry.getKey().contains(normalizedQuery) || normalizedQuery.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static String getSupportedFoodsHint() {
        return "Supported foods: " + String.join(", ", Arrays.asList(
                "apple", "banana", "egg", "chicken breast", "rice",
                "bread", "oats", "milk", "paneer", "chapati",
                "idli", "dosa", "puttu", "appam", "dal", "fish curry",
                "pizza", "burger", "fries", "sandwich", "noodles",
                "pasta", "fried rice", "lemon rice", "puliyogare", "samosa"
        ));
    }

    private static String normalize(String value) {
        return value.trim()
                .toLowerCase(Locale.US)
                .replaceAll("[^a-z0-9 ]", "")
                .replaceAll("\\s+", " ");
    }
}
