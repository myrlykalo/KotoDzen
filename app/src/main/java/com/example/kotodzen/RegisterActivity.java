package com.example.kotodzen;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Экран регистрации.
 * Сохраняет данные пользователя в SQLite с хешированием пароля.
 */
public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword;
    private TextInputLayout tilName, tilEmail, tilPassword;
    private MaterialButton btnRegister, tvToLogin;
    private SharedPreferences sharedPreferences;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        sharedPreferences = getSharedPreferences("KotoDzenPrefs", MODE_PRIVATE);
        dbHelper = DatabaseHelper.getInstance(this);

        tilName = findViewById(R.id.tilRegName);
        tilEmail = findViewById(R.id.tilRegEmail);
        tilPassword = findViewById(R.id.tilRegPassword);
        etName = findViewById(R.id.etRegName);
        etEmail = findViewById(R.id.etRegEmail);
        etPassword = findViewById(R.id.etRegPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvToLogin = findViewById(R.id.tvToLogin);

        // Убираем ошибки при вводе
        etName.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && tilName != null) tilName.setError(null);
        });
        etEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && tilEmail != null) tilEmail.setError(null);
        });
        etPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && tilPassword != null) tilPassword.setError(null);
        });

        btnRegister.setOnClickListener(v -> attemptRegister());
        tvToLogin.setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        String name = etName.getText() != null ? etName.getText().toString().trim() : "";
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        // Сброс ошибок
        tilName.setError(null);
        tilEmail.setError(null);
        tilPassword.setError(null);

        boolean hasError = false;

        // Валидация имени
        if (name.isEmpty()) {
            tilName.setError(getString(R.string.error_name_empty));
            hasError = true;
        }

        // Валидация email
        if (email.isEmpty()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            hasError = true;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            hasError = true;
        }

        // Валидация пароля
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_password_short));
            hasError = true;
        } else if (password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_short));
            hasError = true;
        }

        if (hasError) return;

        // Проверка уникальности email
        if (dbHelper.isEmailRegistered(email)) {
            tilEmail.setError(getString(R.string.error_email_taken));
            return;
        }

        // Регистрация в БД
        boolean success = dbHelper.registerUser(name, email, password);

        if (success) {
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString("userName", name);
            editor.putString("userEmail", email.toLowerCase().trim());
            editor.putBoolean("isLoggedIn", true);
            editor.putLong("registrationDate", System.currentTimeMillis());
            editor.apply();

            Toast.makeText(this, "Регистрация успешна! 🎉", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, MainActivity.class));
            finishAffinity();
        } else {
            Toast.makeText(this, "Ошибка регистрации", Toast.LENGTH_SHORT).show();
        }
    }
}
