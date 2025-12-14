package com.example.nexus;

import android.app.*;
import android.content.*;
import android.database.Cursor;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MidnightTaskNotifier extends BroadcastReceiver {

    private static final String TAG = "MidnightTaskNotifier";

    @Override
    public void onReceive(Context context, Intent intent) {

        try {
            // 🔓 Unlock DB explicitly (receiver may run cold)
            SecureDatabaseManager
                    .getInstance()
                    .unlockDatabase(context.getApplicationContext());

            DatabaseHelper db =
                    SecureDatabaseManager
                            .getInstance()
                            .getDatabaseHelper();

            notifyTodayTasks(context, db);
            autoDeletePastTasks(db);
            scheduleNextNotification(context);

        } catch (Exception e) {
            Log.e(TAG, "Midnight task processing failed", e);
        } finally {
            // 🔐 Always lock DB after receiver finishes
            SecureDatabaseManager
                    .getInstance()
                    .lockDatabase();
        }
    }

    // -------------------------------------------------
    // TODAY TASK NOTIFICATIONS
    // -------------------------------------------------

    private void notifyTodayTasks(Context context, DatabaseHelper db) {

        String today =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.getDefault()
                ).format(new Date());

        Cursor cursor = db.getDb().rawQuery(
                "SELECT title, description, type FROM tasks WHERE date = ?",
                new String[]{today}
        );

        int notificationId = 100;

        while (cursor.moveToNext()) {
            String title = cursor.getString(0);
            String description = cursor.getString(1);
            String type = cursor.getString(2);

            String notifTitle =
                    "Your " + type + " \"" + title + "\" is due today";

            showNotification(
                    context,
                    notificationId++,
                    notifTitle,
                    description
            );
        }

        cursor.close();
    }

    // -------------------------------------------------
    // AUTO DELETE PAST TASKS
    // -------------------------------------------------

    private void autoDeletePastTasks(DatabaseHelper db) {

        String today =
                new SimpleDateFormat(
                        "yyyy-MM-dd",
                        Locale.getDefault()
                ).format(new Date());

        Cursor cursor = db.getDb().rawQuery(
                "SELECT title, description FROM tasks WHERE date < ?",
                new String[]{today}
        );

        while (cursor.moveToNext()) {
            String title = cursor.getString(0);
            String description = cursor.getString(1);

            // Reuse centralized delete + logging logic
            db.deleteTaskByContent(title, description);
        }

        cursor.close();
    }

    // -------------------------------------------------
    // NOTIFICATION
    // -------------------------------------------------

    private void showNotification(
            Context context,
            int id,
            String title,
            String description
    ) {
        NotificationManager manager =
                (NotificationManager)
                        context.getSystemService(Context.NOTIFICATION_SERVICE);

        String channelId = "daily_task_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel =
                    new NotificationChannel(
                            channelId,
                            "Daily Task Reminders",
                            NotificationManager.IMPORTANCE_DEFAULT
                    );
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(context, channelId)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setContentTitle(title)
                        .setContentText(description)
                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText(description)
                        )
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                        .setSound(Settings.System.DEFAULT_NOTIFICATION_URI);

        manager.notify(id, builder.build());
    }

    // -------------------------------------------------
    // SCHEDULING
    // -------------------------------------------------

    public static void scheduleNextNotification(Context context) {

        Intent intent =
                new Intent(context, MidnightTaskNotifier.class);

        PendingIntent pendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        0,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT
                                | PendingIntent.FLAG_IMMUTABLE
                );

        AlarmManager alarmManager =
                (AlarmManager)
                        context.getSystemService(Context.ALARM_SERVICE);

        java.util.Calendar calendar =
                java.util.Calendar.getInstance();

        calendar.set(
                java.util.Calendar.HOUR_OF_DAY, 0
        );
        calendar.set(
                java.util.Calendar.MINUTE, 0
        );
        calendar.set(
                java.util.Calendar.SECOND, 0
        );
        calendar.set(
                java.util.Calendar.MILLISECOND, 0
        );

        if (calendar.getTimeInMillis()
                <= System.currentTimeMillis()) {
            calendar.add(
                    java.util.Calendar.DAY_OF_YEAR,
                    1
            );
        }

        if (alarmManager == null) return;

        try {
            boolean canScheduleExact = true;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                canScheduleExact =
                        alarmManager.canScheduleExactAlarms();

                if (!canScheduleExact) {
                    Intent settingsIntent =
                            new Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                            );
                    settingsIntent.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK
                    );
                    context.startActivity(settingsIntent);
                }
            }

            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
                Log.d(TAG,
                        "Exact alarm scheduled: " + calendar.getTime());
            } else {
                alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                );
                Log.w(TAG,
                        "Fallback to repeating alarm");
            }

        } catch (SecurityException e) {
            Log.e(TAG, "Alarm scheduling failed", e);
            Toast.makeText(
                    context,
                    "Alarm permission denied",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
