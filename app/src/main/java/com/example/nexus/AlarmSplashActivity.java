package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.content.Intent;
import android.util.Log;
import android.widget.ImageView;
import android.widget.Button;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class AlarmSplashActivity extends AppCompatActivity {
    private MediaPlayer mediaPlayer;
    private static final String TAG = "AlarmSplashActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Check for required intent extra
        Intent intent = getIntent();
        String alarmTime = intent.getStringExtra("alarm_time");

        if (alarmTime == null) {
            Log.w(TAG, "Launched without alarm_time. Finishing.");
            Toast.makeText(this, "Invalid alarm launch.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_alarm_splash); // Using splash layout

        // Set image if needed (optional if already defined in XML)
        ImageView alarmImage = findViewById(R.id.alarmImage);
        alarmImage.setImageResource(R.drawable.alarm);

        // Play alarm sound
        mediaPlayer = MediaPlayer.create(this, R.raw.alarm);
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
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
