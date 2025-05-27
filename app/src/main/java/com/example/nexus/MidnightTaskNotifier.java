package com.example.nexus;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MidnightTaskNotifier extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        triggerTodayTaskNotifications(context);  // Notify today's tasks
        autoDeletePastTasks(context);            // Then delete old tasks
        scheduleNextNotification(context);       // Schedule for next midnight
    }

    private void triggerTodayTaskNotifications(Context context) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Cursor cursor = db.rawQuery("SELECT title, description, type FROM tasks WHERE date = ?", new String[]{today});

        int notificationId = 100;
        while (cursor.moveToNext()) {
            String title = cursor.getString(0);
            String description = cursor.getString(1);
            String type = cursor.getString(2);

            String notificationTitle = "Your " + type + " \"" + title + "\" is due today";
            String notificationText = description;

            showNotification(context, notificationId++, notificationTitle, notificationText);
        }

        cursor.close();
        db.close();
    }

    private void autoDeletePastTasks(Context context) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String currentDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Cursor cursor = db.rawQuery(
                "SELECT date, title, description, priority FROM tasks WHERE date < ?",
                new String[]{ currentDate }
        );

        while (cursor.moveToNext()) {
            String date = cursor.getString(0);
            String title = cursor.getString(1);
            String description = cursor.getString(2);

            // Log the deletion
            ContentValues logValues = new ContentValues();
            logValues.put("type", "task");
            logValues.put("title", title);
            logValues.put("description", description);
            logValues.put("timestamp", getCurrentTimestamp());
            db.insert("log", null, logValues);

            // Delete the task by date, title, and description (fix)
            db.delete("tasks", "date = ? AND title = ? AND description = ?", new String[]{ date, title, description });
        }

        cursor.close();
        db.close();
    }

    private String getCurrentTimestamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private void showNotification(Context context, int id, String title, String description) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "daily_task_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "Daily Task Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(description)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(description))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setSound(Settings.System.DEFAULT_NOTIFICATION_URI);

        manager.notify(id, builder.build());
    }

    private static void showInstantNotification(Context context, int id, String title, String description) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        String channelId = "debug_task_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "Debug Task Notifications",
                    NotificationManager.IMPORTANCE_HIGH
            );
            manager.createNotificationChannel(channel);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(description)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(description))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setSound(Settings.System.DEFAULT_NOTIFICATION_URI);

        manager.notify(id, builder.build());
    }


    public static void triggerTestNotification(Context context) {
        DatabaseHelper dbHelper = new DatabaseHelper(context);
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT title, description, type, date FROM tasks", null);

        int notificationId = 999; // Separate ID range for debug
        while (cursor.moveToNext()) {
            String title = cursor.getString(0);
            String description = cursor.getString(1);
            String type = cursor.getString(2);
            String date = cursor.getString(3);

            String message = "[DEBUG] " + type + " on " + date + ": " + title;
            showInstantNotification(context, notificationId++, message, description);
        }

        cursor.close();
        db.close();
    }


    public static void scheduleNextNotification(Context context) {
        Intent intent = new Intent(context, MidnightTaskNotifier.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1);
        }

        if (alarmManager != null) {
            try {
                boolean canScheduleExact = true;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    canScheduleExact = alarmManager.canScheduleExactAlarms();
                    if (!canScheduleExact) {
                        Toast.makeText(context, "Exact alarms not permitted. Enable in settings.", Toast.LENGTH_LONG).show();
                        Intent settingsIntent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        context.startActivity(settingsIntent);
                    }
                }

                if (canScheduleExact) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                    Log.d("MidnightTaskNotifier", "Exact alarm scheduled for: " + calendar.getTime());
                } else {
                    alarmManager.setRepeating(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            AlarmManager.INTERVAL_DAY,
                            pendingIntent
                    );
                    Toast.makeText(context, "Using fallback daily repeating alarm.", Toast.LENGTH_SHORT).show();
                    Log.w("MidnightTaskNotifier", "Fallback to repeating alarm.");
                }

            } catch (SecurityException e) {
                Log.e("MidnightTaskNotifier", "Cannot schedule alarm: " + e.getMessage());
                Toast.makeText(context, "Alarm permission denied.", Toast.LENGTH_LONG).show();
            }
        }
    }
}
