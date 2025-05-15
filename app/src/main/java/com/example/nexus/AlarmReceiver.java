package com.example.nexus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

public class AlarmReceiver extends BroadcastReceiver {

    public static final String ACTION_ALARM_TRIGGERED = "com.example.nexus.ALARM_TRIGGERED";
    public static final String ACTION_CHECK_ALARM_PERMISSION = "com.example.nexus.CHECK_ALARM_PERMISSION";
    public static final String ACTION_BOOT_COMPLETED = Intent.ACTION_BOOT_COMPLETED;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        Log.d("AlarmReceiver", "Received action: " + action);

        if (ACTION_ALARM_TRIGGERED.equals(action)) {
            // 🔔 Handle actual alarm event
            Intent serviceIntent = new Intent(context, AlarmService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }

        } else if (ACTION_CHECK_ALARM_PERMISSION.equals(action)) {
            // ✅ Handle alarm permission check (from AlarmPermissionReceiver)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!context.getSystemService(android.app.AlarmManager.class).canScheduleExactAlarms()) {
                    Toast.makeText(context, "Enable Exact Alarm Permission", Toast.LENGTH_LONG).show();
                    Intent settingsIntent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    settingsIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    context.startActivity(settingsIntent);
                }
            }

        } else if (ACTION_BOOT_COMPLETED.equals(action)) {
            // 🔄 Re-register alarms if needed after reboot
            Log.i("AlarmReceiver", "Boot completed — Reinitializing alarms (if implemented)");
            // TODO: Add your logic here to restore alarms from DB

        } else {
            Log.w("AlarmReceiver", "Unknown action received: " + action);
        }
    }
}
