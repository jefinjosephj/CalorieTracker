package com.example.calorietracker;

public class NutritionInfo {

    private final String displayName;
    private final double caloriesPer100g;
    private final double proteinPer100g;
    private final double carbsPer100g;
    private final double fatsPer100g;

    public NutritionInfo(String displayName,
                         double caloriesPer100g,
                         double proteinPer100g,
                         double carbsPer100g,
                         double fatsPer100g) {
        this.displayName = displayName;
        this.caloriesPer100g = caloriesPer100g;
        this.proteinPer100g = proteinPer100g;
        this.carbsPer100g = carbsPer100g;
        this.fatsPer100g = fatsPer100g;
    }

    public String getDisplayName() {
        return displayName;
    }

    public double getCaloriesPer100g() {
        return caloriesPer100g;
    }

    public double getProteinPer100g() {
        return proteinPer100g;
    }

    public double getCarbsPer100g() {
        return carbsPer100g;
    }

    public double getFatsPer100g() {
        return fatsPer100g;
    }
}
