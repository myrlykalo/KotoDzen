package com.example.kotodzen;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

/**
 * Сервис для отправки напоминаний.
 * Запускается после кормления и через 10 секунд отправляет тихое уведомление.
 */
public class ReminderService extends Service {

    private static final String CHANNEL_ID = "KotoDzenChannel";
    private Handler handler;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Проверяем настройку уведомлений
        SharedPreferences prefs = getSharedPreferences("KotoDzenPrefs", MODE_PRIVATE);
        boolean notifEnabled = prefs.getBoolean("notifFeed", true);

        if (!notifEnabled) {
            stopSelf();
            return START_NOT_STICKY;
        }

        // Используем Handler с явным Looper
        handler = new Handler(Looper.getMainLooper());
        handler.postDelayed(this::sendNotification, 10000);

        return START_NOT_STICKY;
    }

    private void sendNotification() {
        NotificationManager notificationManager =
                (NotificationManager) getSystemService(NOTIFICATION_SERVICE);

        // Создание канала уведомлений для Android 8.0+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notif_channel_name),
                    // IMPORTANCE_LOW — без звука
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Тихие напоминания об уходе за питомцем");
            channel.enableVibration(false);
            channel.setSound(null, null);
            notificationManager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(getString(R.string.notif_title))
                .setContentText(getString(R.string.notif_text))
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .setSound(null)
                .setVibrate(null);

        notificationManager.notify(1, builder.build());

        stopSelf();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
