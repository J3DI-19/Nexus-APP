package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;

public class AlarmSplashActivity extends AppCompatActivity {
    private MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_splash); // Using splash layout

        // Set image if needed (optional if already defined in XML)
        ImageView alarmImage = findViewById(R.id.alarmImage);
        alarmImage.setImageResource(R.drawable.alarm);

        // Play alarm sound
        mediaPlayer = MediaPlayer.create(this, R.raw.yo_phone_linging);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(true); // or false if you don't want loop
            mediaPlayer.start();
        }

        // Button to stop alarm
        Button dismissButton = findViewById(R.id.dismissButton);
        dismissButton.setOnClickListener(v -> {
            stopAndReleaseMediaPlayer();
            finish(); // Close activity
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAndReleaseMediaPlayer();
    }

    private void stopAndReleaseMediaPlayer() {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
