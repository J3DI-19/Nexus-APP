package com.example.nexus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;

public class AlarmReceiver extends BroadcastReceiver {

    private static final String CHANNEL_ID = "alarm_channel";
    private static final String TAG = "AlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "onReceive triggered");

        String alarmTime = intent.getStringExtra("alarm_time");
        Log.d(TAG, "Alarm time received: " + alarmTime);

        // Block if alarm_time is null
        if (alarmTime == null) {
            Log.w("AlarmReceiver", "Received alarm without alarm_time. Skipping notification.");
            return;
        }

        // Show a toast for immediate visual feedback (if system allows)
        Toast.makeText(context, "Alarm Triggered! Time: " + alarmTime, Toast.LENGTH_LONG).show();

        // Launch AlarmSplashActivity
        Intent splashIntent = new Intent(context, AlarmSplashActivity.class);
        splashIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // Important when starting activity from receiver
        context.startActivity(splashIntent);

        // Create notification channel and show notification
        createNotificationChannel(context);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.alarm) // Replace with your icon
                .setContentTitle("Alarm Triggered")
                .setContentText("It's time! Set for: " + alarmTime)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        int notificationId = (int) System.currentTimeMillis();
        notificationManager.notify(notificationId, builder.build());

        Log.d(TAG, "Notification sent with ID: " + notificationId);
    }

    private void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Alarm Channel";
            String description = "Channel for alarm notifications";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager =
                    context.getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);

            Log.d(TAG, "Notification channel created");
        }
    }
}
