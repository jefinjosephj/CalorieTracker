package com.example.calorietracker;

import android.app.Application;

public class CalorieTrackerApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeHelper.applySavedTheme(this);
    }
}
