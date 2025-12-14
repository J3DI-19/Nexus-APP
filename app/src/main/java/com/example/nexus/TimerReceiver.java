package com.example.nexus;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;

public class TimerReceiver extends BroadcastReceiver {

    private static final String TAG = "TimerReceiver";
    private static final String CHANNEL_ID = "timer_channel";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !"com.example.nexus.TIMER_ENDED".equals(intent.getAction())) {
            Log.w(TAG, "Ignored unrelated broadcast");
            return;
        }

        long timerId = intent.getLongExtra("TIMER_ID", -1);
        if (timerId == -1) {
            Log.e(TAG, "Invalid TIMER_ID. Aborting.");
            return;
        }

        Log.d(TAG, "Timer ended. ID=" + timerId);

        // -------------------------------------------------
        // 🔴 DISABLE TIMER IN DB (ONE-SHOT)
        // -------------------------------------------------
        try {
            SecureDatabaseManager
                    .getInstance()
                    .getDatabaseHelper()
                    .updateEnabledStatus(timerId, false);

            Log.d(TAG, "Timer disabled in DB. ID=" + timerId);
        } catch (Exception e) {
            Log.e(TAG, "Failed to disable timer in DB", e);
        }

        createNotificationChannel(context);

        // -------------------------------------------------
        // Intent to open TimerSplashActivity
        // -------------------------------------------------
        Intent splashIntent = new Intent(context, TimerSplashActivity.class);
        splashIntent.putExtra("TIMER_ID", timerId);
        splashIntent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        PendingIntent fullScreenIntent =
                PendingIntent.getActivity(
                        context,
                        (int) timerId,
                        splashIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        // -------------------------------------------------
        // Notification
        // -------------------------------------------------
        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.timer)
                        .setContentTitle("Timer Finished")
                        .setContentText("Tap to stop timer")
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_ALARM)
                        .setDefaults(NotificationCompat.DEFAULT_ALL)
                        .setAutoCancel(true)
                        .setContentIntent(fullScreenIntent)
                        .setFullScreenIntent(fullScreenIntent, true);

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        manager.notify((int) timerId, builder.build());
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Timer Notifications",
                            NotificationManager.IMPORTANCE_HIGH
                    );

            channel.setDescription("Notifications for finished timers");
            channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            channel.enableVibration(true);
            channel.enableLights(true);

            NotificationManager manager =
                    context.getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }
}
