package com.example.nexus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.PowerManager;
import android.widget.Toast;

public class AlarmReceiver extends BroadcastReceiver {
    private static Ringtone ringtone;

    @Override
    public void onReceive(Context context, Intent intent) {
        // Wake up the device
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Nexus:AlarmWakeLock");

        try {
            wakeLock.acquire(30000); // Keep device awake for 30 seconds

            // Get the default alarm sound
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }

            // Play the ringtone
            if (ringtone == null) {
                ringtone = RingtoneManager.getRingtone(context, alarmUri);
            }
            if (!ringtone.isPlaying()) {
                ringtone.play();
            }

            // Show a toast message
            Toast.makeText(context, "Alarm ringing!", Toast.LENGTH_LONG).show();

            // Start foreground service to handle alarm (For Android 12+)
            Intent serviceIntent = new Intent(context, AlarmService.class);
            context.startForegroundService(serviceIntent);

        } finally {
            if (wakeLock.isHeld()) {
                wakeLock.release();
            }
        }
    }

    public static void stopAlarm() {
        if (ringtone != null && ringtone.isPlaying()) {
            ringtone.stop();
            ringtone = null;
        }
    }
}
