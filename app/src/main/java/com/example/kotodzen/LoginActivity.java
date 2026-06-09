package com.example.kotodzen;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Экран входа.
 * Проверяет наличие сохраненной сессии или авторизует через БД.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private TextInputLayout tilEmail, tilPassword;
    private MaterialButton btnLogin, tvToRegister;
    private SharedPreferences sharedPreferences;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Применение сохранённой темы до setContentView
        sharedPreferences = getSharedPreferences("KotoDzenPrefs", MODE_PRIVATE);
        boolean isDark = sharedPreferences.getBoolean("darkTheme", false);
        AppCompatDelegate.setDefaultNightMode(
                isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);

        super.onCreate(savedInstanceState);

        // Проверка: залогинен ли пользователь
        if (sharedPreferences.getBoolean("isLoggedIn", false)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        dbHelper = DatabaseHelper.getInstance(this);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvToRegister = findViewById(R.id.tvToRegister);

        // Убираем ошибки при вводе
        etEmail.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && tilEmail != null) tilEmail.setError(null);
        });
        etPassword.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus && tilPassword != null) tilPassword.setError(null);
        });

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvToRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        // Сброс ошибок
        tilEmail.setError(null);
        tilPassword.setError(null);

        boolean hasError = false;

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

        // Реальная проверка через БД
        String userName = dbHelper.loginUser(email, password);

        if (userName != null) {
            // Успешный вход
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putBoolean("isLoggedIn", true);
            editor.putString("userName", userName);
            editor.putString("userEmail", email.toLowerCase().trim());
            editor.apply();

            startActivity(new Intent(this, MainActivity.class));
            finish();
        } else {
            // Ошибка входа
            tilEmail.setError(getString(R.string.error_login_failed));
            // Вибрация анимации на карточке
            findViewById(R.id.loginCard).animate()
                    .translationX(20f).setDuration(50)
                    .withEndAction(() ->
                            findViewById(R.id.loginCard).animate()
                                    .translationX(-20f).setDuration(50)
                                    .withEndAction(() ->
                                            findViewById(R.id.loginCard).animate()
                                                    .translationX(0f).setDuration(50).start())
                                    .start())
                    .start();
        }
    }
}
