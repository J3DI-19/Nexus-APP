package com.example.nexus;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.widget.Toast;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Toast.makeText(context, "Alarm Triggered!", Toast.LENGTH_LONG).show();

        // Play an alarm sound
        MediaPlayer mediaPlayer = MediaPlayer.create(context, R.raw.yo_phone_linging);
        mediaPlayer.start();

        // Release media player resources after playing
        mediaPlayer.setOnCompletionListener(mp -> {
            mp.release();
        });
    }
}
