package com.example.nexus;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import java.util.Calendar;
import java.util.List;

public class AlarmManagerUtil {

    private static final String TAG = "AlarmManagerUtil";

    // Sets a one-time alarm (default fallback)
    public static void setAlarm(Context context, int hour, int minute, int id, String label) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.putExtra("alarm_time", label);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    Log.d(TAG, "Can schedule exact alarms. Setting exact alarm.");
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                } else {
                    Log.w(TAG, "Cannot schedule exact alarms! Falling back to set().");
                    alarmManager.set(
                            AlarmManager.RTC_WAKEUP,
                            calendar.getTimeInMillis(),
                            pendingIntent
                    );
                }
            } else {
                Log.d(TAG, "SDK < S, setting exact alarm without permission check.");
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            }
            Log.d(TAG, "Alarm set for: " + calendar.getTime().toString() + " with ID: " + id);
        } catch (SecurityException se) {
            Log.e(TAG, "SecurityException: Missing permission to schedule exact alarms!", se);
        } catch (Exception e) {
            Log.e(TAG, "Exception while setting alarm", e);
        }
    }

    // Sets repeating weekly alarms for selected days
    public static void setRepeatingAlarmsForDays(Context context, int hour, int minute, String label, List<String> days) {
        for (String day : days) {
            int dayOfWeek = getCalendarDayFromString(day);
            if (dayOfWeek == -1) continue;

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.DAY_OF_WEEK, dayOfWeek);
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);

            // If the scheduled day and time is already past, roll to next week
            if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
                calendar.add(Calendar.WEEK_OF_YEAR, 1);
            }

            int id = (label + day).hashCode();

            Intent intent = new Intent(context, AlarmReceiver.class);
            intent.putExtra("alarm_time", label);
            intent.putExtra("repeat_day", day);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

            alarmManager.setRepeating(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    AlarmManager.INTERVAL_DAY * 7,  // Repeat weekly
                    pendingIntent
            );

            Log.d(TAG, "Repeating alarm set for " + day + " at " + label + " with ID: " + id);
        }
    }

    // Cancel a one-time alarm or repeating alarm
    public static void cancelAlarm(Context context, int id) {
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarmManager.cancel(pendingIntent);
        Log.d(TAG, "Alarm canceled with ID: " + id);
    }

    // Cancel a specific repeating alarm for a day
    public static void cancelAlarmForDay(Context context, String label, String day) {
        int id = (label + day).hashCode();
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        alarmManager.cancel(pendingIntent);
        Log.d(TAG, "Repeating alarm canceled for " + day + " with ID: " + id);
    }

    // Converts string day names to Calendar constants
    private static int getCalendarDayFromString(String day) {
        switch (day) {
            case "Sunday": return Calendar.SUNDAY;
            case "Monday": return Calendar.MONDAY;
            case "Tuesday": return Calendar.TUESDAY;
            case "Wednesday": return Calendar.WEDNESDAY;
            case "Thursday": return Calendar.THURSDAY;
            case "Friday": return Calendar.FRIDAY;
            case "Saturday": return Calendar.SATURDAY;
            default: return -1;
        }
    }
}
