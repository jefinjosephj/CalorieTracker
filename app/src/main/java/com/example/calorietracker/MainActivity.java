package com.example.calorietracker;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$";

    private EditText emailEditText;
    private EditText passwordEditText;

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
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ScrollView loginScrollView = findViewById(R.id.main);
        FormUiHelper.applyKeyboardAwareInsets(loginScrollView);

        emailEditText = findViewById(R.id.emailEditText);
        passwordEditText = findViewById(R.id.passwordEditText);
        Button loginButton = findViewById(R.id.loginButton);
        Button registerButton = findViewById(R.id.registerButton);

        FormUiHelper.bindScrollOnFocus(loginScrollView, emailEditText, passwordEditText);

        loginButton.setOnClickListener(v -> login());
        registerButton.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, RegisterActivity.class));
            overridePendingTransition(0, 0);
        });

        playIntroAnimation();
    }

    private void playIntroAnimation() {
        ImageView logoImage = findViewById(R.id.logoImage);
        View loginCard = findViewById(R.id.loginCard);

        loginCard.setAlpha(0f);
        loginCard.setTranslationY(36f);

        ObjectAnimator logoScaleX = ObjectAnimator.ofFloat(logoImage, View.SCALE_X, 1f, 1.06f);
        ObjectAnimator logoScaleY = ObjectAnimator.ofFloat(logoImage, View.SCALE_Y, 1f, 1.06f);
        logoScaleX.setRepeatCount(ValueAnimator.INFINITE);
        logoScaleY.setRepeatCount(ValueAnimator.INFINITE);
        logoScaleX.setRepeatMode(ValueAnimator.REVERSE);
        logoScaleY.setRepeatMode(ValueAnimator.REVERSE);
        logoScaleX.setDuration(1200);
        logoScaleY.setDuration(1200);

        ObjectAnimator cardFade = ObjectAnimator.ofFloat(loginCard, View.ALPHA, 0f, 1f);
        ObjectAnimator cardSlide = ObjectAnimator.ofFloat(loginCard, View.TRANSLATION_Y, 36f, 0f);
        cardFade.setDuration(450);
        cardSlide.setDuration(450);

        AnimatorSet logoPulse = new AnimatorSet();
        logoPulse.playTogether(logoScaleX, logoScaleY);
        logoPulse.start();

        AnimatorSet cardIntro = new AnimatorSet();
        cardIntro.playTogether(cardFade, cardSlide);
        cardIntro.start();
    }

    private void login() {
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Enter a valid email");
            return;
        }

        if (TextUtils.isEmpty(password) || !password.matches(PASSWORD_REGEX)) {
            passwordEditText.setError("Use a valid password format");
            return;
        }

        FirebaseSyncManager.loginUser(this, email, password, new FirebaseSyncManager.UserCallback() {
            @Override
            public void onSuccess(UserAccount userAccount) {
                Toast.makeText(MainActivity.this, "Login successful", Toast.LENGTH_SHORT).show();
                openHomeAndFinish();
            }

            @Override
            public void onError(String message) {
                passwordEditText.setError("Account not found or password is incorrect");
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openHomeAndFinish() {
        startActivity(new Intent(this, HomeActivity.class));
        overridePendingTransition(0, 0);
        finish();
    }
}
