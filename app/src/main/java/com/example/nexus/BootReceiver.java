package com.example.nexus;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import java.util.Calendar;
import java.util.List;

public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        Log.d(TAG, "BOOT_COMPLETED received. Restoring alarms & timers.");

        try {
            // 🔓 Unlock encrypted DB (receiver runs cold)
            SecureDatabaseManager
                    .getInstance()
                    .unlockDatabase(context.getApplicationContext());

            DatabaseHelper db =
                    SecureDatabaseManager
                            .getInstance()
                            .getDatabaseHelper();

            restoreAlarms(context, db);
            disableTimers(db);

        } catch (Exception e) {
            Log.e(TAG, "Boot restore failed", e);
        } finally {
            // 🔐 Always lock DB
            SecureDatabaseManager
                    .getInstance()
                    .lockDatabase();
        }
    }

    // -------------------------------------------------
    // Restore ENABLED alarms only
    // -------------------------------------------------

    private void restoreAlarms(Context context, DatabaseHelper db) {

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);

        if (alarmManager == null) return;

        List<AlarmTimerAdapter.AlarmTimerItem> items =
                db.getAllAlarmsAndTimers();

        for (AlarmTimerAdapter.AlarmTimerItem item : items) {

            if (!item.isEnabled()) continue;
            if (!"Alarm".equals(item.getType())) continue;

            long triggerTime = computeNextAlarmTime(item.getTime());
            if (triggerTime <= System.currentTimeMillis()) continue;

            Intent alarmIntent = new Intent(context, AlarmReceiver.class);
            alarmIntent.setAction("com.example.nexus.ALARM_TRIGGERED");
            alarmIntent.putExtra("alarm_id", item.getId());
            alarmIntent.putExtra("alarm_time", item.getTime());

            PendingIntent pi =
                    PendingIntent.getBroadcast(
                            context,
                            (int) item.getId(),
                            alarmIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT |
                                    PendingIntent.FLAG_IMMUTABLE
                    );

            try {
                // ✅ Android 12+ exact alarm permission check
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        !alarmManager.canScheduleExactAlarms()) {

                    Log.w(TAG, "Exact alarm permission missing. Alarm ID="
                            + item.getId() + " not restored");

                    // Optional: prompt user later via UI
                    continue;
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerTime,
                            pi
                    );
                } else {
                    alarmManager.setExact(
                            AlarmManager.RTC_WAKEUP,
                            triggerTime,
                            pi
                    );
                }

                Log.d(TAG, "Restored alarm ID=" + item.getId()
                        + " at " + triggerTime);

            } catch (SecurityException se) {
                Log.e(TAG,
                        "Exact alarm denied for ID=" + item.getId(), se);
            }
        }
    }

    // -------------------------------------------------
    // Disable timers after reboot (correct behavior)
    // -------------------------------------------------

    private void disableTimers(DatabaseHelper db) {

        List<AlarmTimerAdapter.AlarmTimerItem> items =
                db.getAllAlarmsAndTimers();

        for (AlarmTimerAdapter.AlarmTimerItem item : items) {

            if (!item.isEnabled()) continue;
            if (!"Timer".equals(item.getType())) continue;

            // ❗ Timers cannot survive reboot meaningfully
            db.updateEnabledStatus(item.getId(), false);

            Log.d(TAG, "Timer disabled after reboot. ID=" + item.getId());
        }
    }

    // -------------------------------------------------
    // Helpers
    // -------------------------------------------------

    private long computeNextAlarmTime(String time) {

        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }

        return cal.getTimeInMillis();
    }
}
