package com.example.calorietracker;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        if (FirebaseSyncManager.isSignedIn()) {
            FirebaseSyncManager.refreshCurrentUserCache(this, new FirebaseSyncManager.CompletionCallback() {
                @Override
                public void onSuccess() {
                    openHomeAndFinish();
                }

                @Override
                public void onError(String message) {
                    openHomeAndFinish();
                }
            });
        } else {
            EdgeToEdge.enable(this);
            setContentView(R.layout.activity_welcome);
            ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.welcomeRoot), (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
                return insets;
            });

            Button loginButton = findViewById(R.id.welcomeLoginButton);
            Button registerButton = findViewById(R.id.welcomeRegisterButton);

            loginButton.setOnClickListener(v -> openScreen(MainActivity.class));
            registerButton.setOnClickListener(v -> openScreen(RegisterActivity.class));
        }
    }

    private void openScreen(Class<?> destination) {
        startActivity(new Intent(WelcomeActivity.this, destination));
        overridePendingTransition(0, 0);
    }

    private void openHomeAndFinish() {
        startActivity(new Intent(this, HomeActivity.class));
        overridePendingTransition(0, 0);
        finish();
    }
}
