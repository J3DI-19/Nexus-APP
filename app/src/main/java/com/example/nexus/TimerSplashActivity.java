package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TimerSplashActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timer_splash);

        // -----------------------------
        // Views
        // -----------------------------
        TextView titleText = findViewById(R.id.titleText);
        TextView timeText  = findViewById(R.id.currentTimeText);
        ImageView timerImage = findViewById(R.id.splashImage);
        Button dismissButton = findViewById(R.id.dismissButton);

        timerImage.setImageResource(R.drawable.timer);

        // -----------------------------
        // Timer name
        // -----------------------------
        String timerName = getIntent().getStringExtra("timer_name");
        if (timerName == null || timerName.trim().isEmpty()) {
            timerName = "Timer Finished";
        }
        titleText.setText(timerName);

        // -----------------------------
        // Current time
        // -----------------------------
        String now = new SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(new Date());
        timeText.setText(now);

        // -----------------------------
        // Sound
        // -----------------------------
        mediaPlayer = MediaPlayer.create(this, R.raw.timer);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(false);
            mediaPlayer.start();
        }

        // -----------------------------
        // Dismiss actions
        // -----------------------------
        dismissButton.setOnClickListener(v -> dismissTimer());

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        dismissTimer();
                    }
                }
        );
    }

    private void dismissTimer() {
        stopAndReleaseMediaPlayer();
        finish();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopAndReleaseMediaPlayer();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAndReleaseMediaPlayer();
    }

    private void stopAndReleaseMediaPlayer() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
