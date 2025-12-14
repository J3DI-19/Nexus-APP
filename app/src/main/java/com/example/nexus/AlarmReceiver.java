package com.example.nexus;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String TAG = "AlarmReceiver";
    private static final String CHANNEL_ID = "alarm_channel";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !"com.example.nexus.ALARM_TRIGGERED".equals(intent.getAction())) {
            Log.w(TAG, "Ignored unrelated broadcast");
            return;
        }

        String alarmTime = intent.getStringExtra("alarm_time");
        String repeatDay = intent.getStringExtra("repeat_day");
        long alarmId = intent.getLongExtra("alarm_id", -1);

        if (alarmTime == null || alarmId == -1) {
            Log.e(TAG, "Missing alarm data. Cannot proceed.");
            return;
        }

        Log.d(TAG, "Alarm triggered at " + alarmTime +
                (repeatDay != null ? (" | Repeat: " + repeatDay) : ""));

        // -------------------------------------------------
        // 🔴 DISABLE ONE-TIME ALARM IN DB
        // -------------------------------------------------
        if (repeatDay == null || repeatDay.trim().isEmpty()) {
            try {
                SecureDatabaseManager
                        .getInstance()
                        .getDatabaseHelper()
                        .updateEnabledStatus(alarmId, false);

                Log.d(TAG, "One-time alarm disabled in DB. ID=" + alarmId);
            } catch (Exception e) {
                Log.e(TAG, "Failed to disable one-time alarm", e);
            }
        }

        createNotificationChannel(context);

        // -------------------------------------------------
        // Intent to launch full-screen alarm UI
        // -------------------------------------------------
        Intent splashIntent = new Intent(context, AlarmSplashActivity.class);
        splashIntent.putExtra("alarm_time", alarmTime);
        splashIntent.putExtra("repeat_day", repeatDay);
        splashIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent fullScreenIntent =
                PendingIntent.getActivity(
                        context,
                        (int) alarmId,
                        splashIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        // -------------------------------------------------
        // Alarm notification
        // -------------------------------------------------
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.alarm)
                        .setContentTitle("Alarm")
                        .setContentText("Alarm set for " + alarmTime)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setAutoCancel(true)
                        .setContentIntent(fullScreenIntent)
                        .setFullScreenIntent(fullScreenIntent, true);

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        manager.notify((int) alarmId, builder.build());
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Alarm Notifications",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setLockscreenVisibility(
                    android.app.Notification.VISIBILITY_PUBLIC
            );

            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }
}
