package com.example.calorietracker;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Patterns;

import java.util.Locale;

public class RegisterActivity extends AppCompatActivity {

    private static final String NAME_REGEX = "^[A-Za-z ]{2,50}$";
    private static final String AGE_REGEX = "^(?:[1-9][0-9]?|1[01][0-9]|120)$";
    private static final String DOB_REGEX = "^(0[1-9]|[12][0-9]|3[01])/(0[1-9]|1[0-2])/(19|20)\\d{2}$";
    private static final String NATIONALITY_REGEX = "^[A-Za-z ]{2,40}$";
    private static final String GENDER_REGEX = "^(male|female|other)$";
    private static final String USERNAME_REGEX = "^[A-Za-z][A-Za-z0-9_]{3,19}$";
    private static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$";

    private EditText nameEditText;
    private EditText ageEditText;
    private EditText dobEditText;
    private EditText nationalityEditText;
    private EditText genderEditText;
    private EditText weightEditText;
    private EditText usernameEditText;
    private EditText emailEditText;
    private EditText passwordEditText;
    private EditText confirmPasswordEditText;
    private CheckBox detailsConfirmCheckBox;
    private ScrollView registerScrollView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applySavedTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        registerScrollView = findViewById(R.id.registerRoot);
        FormUiHelper.applyKeyboardAwareInsets(registerScrollView);
        nameEditText = findViewById(R.id.nameEditText);
        ageEditText = findViewById(R.id.ageEditText);
        dobEditText = findViewById(R.id.dobEditText);
        nationalityEditText = findViewById(R.id.nationalityEditText);
        genderEditText = findViewById(R.id.genderEditText);
        weightEditText = findViewById(R.id.weightEditText);
        usernameEditText = findViewById(R.id.usernameEditText);
        emailEditText = findViewById(R.id.registerEmailEditText);
        passwordEditText = findViewById(R.id.registerPasswordEditText);
        confirmPasswordEditText = findViewById(R.id.confirmPasswordEditText);
        detailsConfirmCheckBox = findViewById(R.id.detailsConfirmCheckBox);
        Button createAccountButton = findViewById(R.id.createAccountButton);
        TextView backToLoginText = findViewById(R.id.backToLoginText);

        setupDobFormatter();
        setupKeyboardAwareScrolling();

        createAccountButton.setOnClickListener(v -> createAccount());
        backToLoginText.setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, 0);
        });
    }

    private void createAccount() {
        String name = nameEditText.getText().toString().trim();
        String age = ageEditText.getText().toString().trim();
        String dob = dobEditText.getText().toString().trim();
        String nationality = nationalityEditText.getText().toString().trim();
        String gender = genderEditText.getText().toString().trim();
        String weightText = weightEditText.getText().toString().trim();
        String username = usernameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String password = passwordEditText.getText().toString().trim();
        String confirmPassword = confirmPasswordEditText.getText().toString().trim();

        if (!name.matches(NAME_REGEX)) {
            nameEditText.setError("Use letters and spaces only");
            return;
        }

        if (!age.matches(AGE_REGEX)) {
            ageEditText.setError("Enter age between 1 and 120");
            return;
        }

        if (!dob.matches(DOB_REGEX)) {
            dobEditText.setError("Use DD/MM/YYYY format");
            return;
        }

        if (!nationality.matches(NATIONALITY_REGEX)) {
            nationalityEditText.setError("Use letters and spaces only");
            return;
        }

        if (!gender.toLowerCase(Locale.ROOT).matches(GENDER_REGEX)) {
            genderEditText.setError("Enter Male, Female, or Other");
            return;
        }

        double weightKg;
        try {
            weightKg = Double.parseDouble(weightText);
        } catch (NumberFormatException exception) {
            weightEditText.setError("Enter a valid weight");
            return;
        }

        if (weightKg < 20 || weightKg > 300) {
            weightEditText.setError("Enter weight between 20 and 300 kg");
            return;
        }

        if (!username.matches(USERNAME_REGEX)) {
            usernameEditText.setError("4-20 chars, start with letter, use letters/numbers/_");
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailEditText.setError("Enter a valid email");
            return;
        }

        if (!password.matches(PASSWORD_REGEX)) {
            passwordEditText.setError("Use uppercase, lowercase, number, symbol, min 8 chars");
            return;
        }

        if (TextUtils.isEmpty(confirmPassword) || !confirmPassword.equals(password)) {
            confirmPasswordEditText.setError("Passwords do not match");
            return;
        }

        if (!detailsConfirmCheckBox.isChecked()) {
            Toast.makeText(this, "Please tick the confirmation checkbox.", Toast.LENGTH_SHORT).show();
            return;
        }

        UserAccount userAccount = new UserAccount(
                name,
                Integer.parseInt(age),
                dob,
                nationality,
                normalizeGender(gender),
                weightKg,
                username,
                email,
                password,
                2000
        );

        FirebaseSyncManager.registerUser(this, userAccount, new FirebaseSyncManager.UserCallback() {
            @Override
            public void onSuccess(UserAccount createdUser) {
                Toast.makeText(RegisterActivity.this, "Account created successfully", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(RegisterActivity.this, HomeActivity.class));
                overridePendingTransition(0, 0);
                finish();
            }

            @Override
            public void onError(String message) {
                Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String normalizeGender(String gender) {
        String trimmed = gender == null ? "" : gender.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return "";
        }
        return trimmed.substring(0, 1).toUpperCase(Locale.ROOT) + trimmed.substring(1);
    }

    private void setupDobFormatter() {
        dobEditText.addTextChangedListener(new TextWatcher() {
            private boolean selfChange;

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No-op.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // No-op.
            }

            @Override
            public void afterTextChanged(Editable editable) {
                if (selfChange) {
                    return;
                }

                String digitsOnly = editable.toString().replaceAll("[^\\d]", "");
                if (digitsOnly.length() > 8) {
                    digitsOnly = digitsOnly.substring(0, 8);
                }

                StringBuilder formatted = new StringBuilder();
                for (int index = 0; index < digitsOnly.length(); index++) {
                    if (index == 2 || index == 4) {
                        formatted.append('/');
                    }
                    formatted.append(digitsOnly.charAt(index));
                }

                String formattedText = formatted.toString();
                if (!formattedText.equals(editable.toString())) {
                    selfChange = true;
                    dobEditText.setText(formattedText);
                    dobEditText.setSelection(formattedText.length());
                    selfChange = false;
                }
            }
        });
    }

    private void setupKeyboardAwareScrolling() {
        FormUiHelper.bindScrollOnFocus(registerScrollView,
                nameEditText,
                ageEditText,
                dobEditText,
                nationalityEditText,
                genderEditText,
                weightEditText,
                usernameEditText,
                emailEditText,
                passwordEditText,
                confirmPasswordEditText,
                detailsConfirmCheckBox);
    }
}
