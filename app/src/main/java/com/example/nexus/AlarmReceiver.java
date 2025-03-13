package com.example.nexus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.util.Log;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "AlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        // Validate intent action
        if (intent == null || !"com.example.nexus.ALARM_TRIGGERED".equals(intent.getAction())) {
            Log.e(TAG, "Received an unknown or malicious broadcast.");
            return;
        }

        Log.d(TAG, "Alarm triggered! Starting alarm service...");

        // Start foreground service to play alarm sound
        Intent serviceIntent = new Intent(context, AlarmService.class);
        context.startForegroundService(serviceIntent);

        // Start Splash Screen when the alarm rings
        Intent alarmScreenIntent = new Intent(context, AlarmScreenActivity.class);
        alarmScreenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(alarmScreenIntent);

        // Wake up the device
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK, "Nexus:AlarmWakeLock");
        wakeLock.acquire(5 * 60 * 1000L);  // Hold wake lock for 5 minutes

        Log.d(TAG, "Wake lock acquired.");

        // Release wake lock after the service starts
        wakeLock.release();
    }
}
