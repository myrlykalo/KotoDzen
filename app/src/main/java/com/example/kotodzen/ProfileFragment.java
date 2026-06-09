package com.example.kotodzen;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.concurrent.TimeUnit;

/**
 * Экран профиля с настройками, статистикой и управлением аккаунтом.
 */
public class ProfileFragment extends Fragment {

    private TextView tvName, tvEmail;
    private TextView tvStatTasks, tvStatFeedings, tvStatDays;
    private MaterialSwitch switchDarkTheme, switchNotifFeed, switchNotifTasks;
    private MaterialButton btnLogout;
    private SharedPreferences sharedPreferences;
    private DatabaseHelper dbHelper;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // Инициализация view
        tvName = view.findViewById(R.id.tvProfileName);
        tvEmail = view.findViewById(R.id.tvProfileEmail);
        tvStatTasks = view.findViewById(R.id.tvStatTasks);
        tvStatFeedings = view.findViewById(R.id.tvStatFeedings);
        tvStatDays = view.findViewById(R.id.tvStatDays);
        switchDarkTheme = view.findViewById(R.id.switchDarkTheme);
        switchNotifFeed = view.findViewById(R.id.switchNotifFeed);
        switchNotifTasks = view.findViewById(R.id.switchNotifTasks);
        btnLogout = view.findViewById(R.id.btnLogout);

        sharedPreferences = requireActivity().getSharedPreferences("KotoDzenPrefs", Context.MODE_PRIVATE);
        dbHelper = DatabaseHelper.getInstance(getContext());

        setupProfile();
        setupSettings();
        setupStats();

        btnLogout.setOnClickListener(v -> showLogoutDialog());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        setupStats();
    }

    /**
     * Настроить отображение профиля.
     */
    private void setupProfile() {
        String name = sharedPreferences.getString("userName", "Неизвестно");
        String email = sharedPreferences.getString("userEmail", "Неизвестно");
        tvName.setText(name);
        tvEmail.setText(email);
    }

    /**
     * Настроить переключатели.
     */
    private void setupSettings() {
        // Тёмная тема
        boolean isDark = sharedPreferences.getBoolean("darkTheme", false);
        switchDarkTheme.setChecked(isDark);
        switchDarkTheme.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("darkTheme", isChecked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });

        // Уведомления о кормлении
        boolean notifFeed = sharedPreferences.getBoolean("notifFeed", true);
        switchNotifFeed.setChecked(notifFeed);
        switchNotifFeed.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("notifFeed", isChecked).apply();
        });

        // Уведомления о задачах
        boolean notifTasks = sharedPreferences.getBoolean("notifTasks", true);
        switchNotifTasks.setChecked(notifTasks);
        switchNotifTasks.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("notifTasks", isChecked).apply();
        });
    }

    /**
     * Обновить статистику.
     */
    private void setupStats() {
        // Выполненные задачи
        int completedTasks = dbHelper.getCompletedTaskCount();
        tvStatTasks.setText(String.valueOf(completedTasks));

        // Количество кормлений
        int feedings = dbHelper.countHistoryByAction("Покормлен");
        tvStatFeedings.setText(String.valueOf(feedings));

        // Дней с нами
        long regDate = sharedPreferences.getLong("registrationDate", System.currentTimeMillis());
        long days = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - regDate) + 1;
        tvStatDays.setText(String.valueOf(days));
    }

    /**
     * Диалог подтверждения выхода.
     */
    private void showLogoutDialog() {
        new AlertDialog.Builder(getContext())
                .setTitle(getString(R.string.logout_title))
                .setMessage(getString(R.string.logout_message))
                .setPositiveButton(getString(R.string.logout_confirm), (dialog, which) -> logout())
                .setNegativeButton(getString(R.string.logout_cancel), null)
                .show();
    }

    /**
     * Выход из аккаунта.
     */
    private void logout() {
        // Сохраняем настройку темы, очищаем остальное
        boolean isDark = sharedPreferences.getBoolean("darkTheme", false);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.clear();
        editor.putBoolean("darkTheme", isDark);
        editor.apply();

        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }
}
