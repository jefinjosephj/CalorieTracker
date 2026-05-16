package com.example.calorietracker;

import android.view.View;
import android.widget.ScrollView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public final class FormUiHelper {

    private FormUiHelper() {
    }

    public static void applyKeyboardAwareInsets(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomInset = Math.max(systemBars.bottom, ime.bottom);
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomInset);
            return insets;
        });
    }

    public static void bindScrollOnFocus(ScrollView scrollView, View... views) {
        for (View view : views) {
            if (view == null) {
                continue;
            }
            view.setOnFocusChangeListener((focusedView, hasFocus) -> {
                if (!hasFocus) {
                    return;
                }
                scrollView.post(() -> scrollView.smoothScrollTo(0,
                        Math.max(0, focusedView.getTop() - 48)));
            });
        }
    }
}
