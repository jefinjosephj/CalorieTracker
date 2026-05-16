package com.example.calorietracker;

import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

public final class ThemeHelper {

    private ThemeHelper() {
    }

    public static void applySavedTheme(Context context) {
        String themeMode = AppPreferences.getThemeMode(context);
        int targetMode = AppPreferences.THEME_DARK.equals(themeMode) ? 
                AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        
        if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
            AppCompatDelegate.setDefaultNightMode(targetMode);
        }
    }
}
