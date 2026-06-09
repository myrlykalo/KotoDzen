package com.example.kotodzen;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * Главный экран (Дашборд).
 * Кормление с cooldown-таймером, сводка задач, мотивационные цитаты.
 */
public class HomeFragment extends Fragment {

    private static final long FEED_COOLDOWN_MS = 30_000; // 30 секунд кулдаун

    private TextView tvWelcome, tvDate, tvCatStatus, tvLastFeed;
    private TextView tvTasksSummary, tvDailyTip;
    private MaterialButton btnFeed;
    private ImageView ivCatIllustration;
    private LinearProgressIndicator homeTasksProgress;

    private SharedPreferences sharedPreferences;
    private DatabaseHelper dbHelper;
    private CountDownTimer cooldownTimer;

    private final String[] dailyTips = {
            "Кошки спят 12–16 часов в день. Не мешайте им отдыхать!",
            "Свежая вода важна! Меняйте её минимум раз в день.",
            "Играйте с котом 15 минут в день для здоровья.",
            "Регулярное вычёсывание уменьшает количество шерсти в доме.",
            "Кошкам нужны высокие точки — полки и деревья для лазания.",
            "Чистите лоток ежедневно, кошки очень чистоплотны.",
            "Витамины и правильный корм — залог здоровья питомца.",
            "Кошки любят рутину. Кормите в одно и то же время.",
            "Когтеточка спасёт вашу мебель от острых коготков!",
            "Разговаривайте с котом — они любят голос хозяина."
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Инициализация view
        tvWelcome = view.findViewById(R.id.tvWelcome);
        tvDate = view.findViewById(R.id.tvDate);
        tvCatStatus = view.findViewById(R.id.tvCatStatus);
        tvLastFeed = view.findViewById(R.id.tvLastFeed);
        tvTasksSummary = view.findViewById(R.id.tvTasksSummary);
        tvDailyTip = view.findViewById(R.id.tvDailyTip);
        btnFeed = view.findViewById(R.id.btnFeed);
        ivCatIllustration = view.findViewById(R.id.ivCatIllustration);
        homeTasksProgress = view.findViewById(R.id.homeTasksProgress);

        sharedPreferences = requireActivity().getSharedPreferences("KotoDzenPrefs", Context.MODE_PRIVATE);
        dbHelper = DatabaseHelper.getInstance(getContext());

        setupWelcome();
        setupDate();
        setupDailyTip();
        updateTasksSummary();
        updateFeedState();

        btnFeed.setOnClickListener(v -> feedCat(view));

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        updateTasksSummary();
        updateFeedState();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (cooldownTimer != null) {
            cooldownTimer.cancel();
        }
    }

    private void setupWelcome() {
        String name = sharedPreferences.getString("userName", "Пользователь");
        tvWelcome.setText(String.format(getString(R.string.welcome_user), name));
    }

    private void setupDate() {
        String dateStr = new SimpleDateFormat("EEEE, d MMMM", new Locale("ru"))
                .format(new Date());
        // Первая буква заглавная
        dateStr = dateStr.substring(0, 1).toUpperCase() + dateStr.substring(1);
        tvDate.setText(dateStr);
    }

    private void setupDailyTip() {
        // Показываем разный совет каждый день
        int dayOfYear = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR);
        int tipIndex = dayOfYear % dailyTips.length;
        tvDailyTip.setText(dailyTips[tipIndex]);
    }

    private void updateTasksSummary() {
        int active = dbHelper.getActiveTaskCount();
        int completed = dbHelper.getCompletedTaskCount();
        int total = active + completed;

        if (total == 0) {
            tvTasksSummary.setText(getString(R.string.home_no_tasks));
            homeTasksProgress.setProgress(0);
        } else {
            tvTasksSummary.setText(String.format(getString(R.string.home_tasks_summary),
                    completed, total));
            int progress = (int) ((completed * 100f) / total);
            homeTasksProgress.setProgress(progress);
        }
    }

    private void updateFeedState() {
        long lastFeedTime = sharedPreferences.getLong("lastFeedTime", 0);
        long elapsed = System.currentTimeMillis() - lastFeedTime;

        if (lastFeedTime > 0) {
            String lastFeedStr = new SimpleDateFormat("HH:mm", Locale.getDefault())
                    .format(new Date(lastFeedTime));
            tvLastFeed.setText(String.format(getString(R.string.home_last_feed), lastFeedStr));
            tvLastFeed.setVisibility(View.VISIBLE);
        } else {
            tvLastFeed.setText("Котик ещё не покормлен сегодня");
            tvLastFeed.setVisibility(View.VISIBLE);
        }

        if (elapsed < FEED_COOLDOWN_MS && lastFeedTime > 0) {
            // Ещё на кулдауне
            tvCatStatus.setText(getString(R.string.cat_status_full));
            tvCatStatus.setTextColor(getResources().getColor(R.color.success));
            startCooldownTimer(FEED_COOLDOWN_MS - elapsed);
        } else {
            // Можно кормить
            tvCatStatus.setText(getString(R.string.cat_status_hungry));
            tvCatStatus.setTextColor(getResources().getColor(R.color.text_primary));
            btnFeed.setEnabled(true);
            btnFeed.setText(getString(R.string.btn_feed));
            btnFeed.setAlpha(1.0f);
        }
    }

    private void feedCat(View rootView) {
        // 1. Анимация подпрыгивания кота
        if (ivCatIllustration != null) {
            ivCatIllustration.animate()
                    .scaleX(1.15f).scaleY(1.15f)
                    .setDuration(200)
                    .withEndAction(() ->
                            ivCatIllustration.animate()
                                    .scaleX(1f).scaleY(1f)
                                    .setDuration(200).start())
                    .start();
        }

        // 2. Обновление состояния
        tvCatStatus.setText(getString(R.string.cat_status_full));
        tvCatStatus.setTextColor(getResources().getColor(R.color.success));

        // 3. Сохраняем время кормления
        long now = System.currentTimeMillis();
        sharedPreferences.edit().putLong("lastFeedTime", now).apply();

        String lastFeedStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(now));
        tvLastFeed.setText(String.format(getString(R.string.home_last_feed), lastFeedStr));

        // 4. Логика базы данных
        String date = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date());
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String userName = sharedPreferences.getString("userName", "Пользователь");
        dbHelper.addLog(date, time, userName, "🍖 Покормлен");

        // 5. Запуск кулдауна
        startCooldownTimer(FEED_COOLDOWN_MS);

        // 6. Сервис уведомлений
        boolean notifEnabled = sharedPreferences.getBoolean("notifFeed", true);
        if (notifEnabled) {
            Intent serviceIntent = new Intent(getContext(), ReminderService.class);
            requireActivity().startService(serviceIntent);
        }

        // 7. Snackbar
        Snackbar.make(rootView, getString(R.string.feed_snackbar), Snackbar.LENGTH_LONG)
                .setBackgroundTint(getResources().getColor(R.color.success))
                .setTextColor(getResources().getColor(R.color.white))
                .show();
    }

    private void startCooldownTimer(long remainingMs) {
        btnFeed.setEnabled(false);
        btnFeed.setAlpha(0.7f);

        if (cooldownTimer != null) {
            cooldownTimer.cancel();
        }

        cooldownTimer = new CountDownTimer(remainingMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                btnFeed.setText(String.format(getString(R.string.btn_feed_cooldown),
                        String.format(Locale.getDefault(), "0:%02d", seconds)));
            }

            @Override
            public void onFinish() {
                btnFeed.setEnabled(true);
                btnFeed.setText(getString(R.string.btn_feed));
                btnFeed.setAlpha(1.0f);
                tvCatStatus.setText(getString(R.string.cat_status_hungry));
                tvCatStatus.setTextColor(getResources().getColor(R.color.text_primary));
            }
        }.start();
    }
}
