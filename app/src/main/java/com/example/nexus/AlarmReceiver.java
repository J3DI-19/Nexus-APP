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
        // Wake up the device if it is sleeping
        PowerManager powerManager = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "NexusPlanner:AlarmWakeLock"
        );
        wakeLock.acquire(30000); // Wake up for 30 seconds

        // Play alarm sound
        Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (alarmUri == null) {
            alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }

        if (ringtone == null) {
            ringtone = RingtoneManager.getRingtone(context, alarmUri);
        }

        if (!ringtone.isPlaying()) {
            ringtone.play();
        }

        // Show a toast message
        Toast.makeText(context, "Alarm is ringing!", Toast.LENGTH_LONG).show();

        // Release the wake lock after the alarm goes off
        wakeLock.release();
    }
}
