package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;

public class TimerSplashActivity extends AppCompatActivity {
    private MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timer_splash); // Using timer splash layout

        // Set image (optional if already in XML)
        ImageView timerImage = findViewById(R.id.timerImage);
        timerImage.setImageResource(R.drawable.timer); // Replace with your actual timer drawable

        // Play timer end sound
        mediaPlayer = MediaPlayer.create(this, R.raw.timer); // Replace with your timer sound file
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(false); // Typically no loop for timer end
            mediaPlayer.start();
        }

        // Dismiss button to stop sound and close splash
        Button dismissButton = findViewById(R.id.dismissTimerButton);
        dismissButton.setOnClickListener(v -> {
            stopAndReleaseMediaPlayer();
            finish(); // Close splash screen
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
