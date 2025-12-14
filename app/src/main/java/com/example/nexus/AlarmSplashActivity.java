package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.content.Intent;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlarmSplashActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;
    private static final String TAG = "AlarmSplashActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_splash);

        // ------------------------------------
        // MATCH XML IDS
        // ------------------------------------
        TextView titleText       = findViewById(R.id.titleText);
        TextView currentTimeText = findViewById(R.id.currentTimeText);
        ImageView splashImage    = findViewById(R.id.splashImage);
        Button dismissButton     = findViewById(R.id.dismissButton);

        splashImage.setImageResource(R.drawable.alarm);

        // ------------------------------------
        // Intent data
        // ------------------------------------
        Intent intent = getIntent();
        String alarmName = intent.getStringExtra("alarm_name");

        if (alarmName == null || alarmName.trim().isEmpty()) {
            alarmName = "Alarm";
        }

        titleText.setText(alarmName);

        // ------------------------------------
        // Current time
        // ------------------------------------
        String now = new SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(new Date());
        currentTimeText.setText(now);

        // ------------------------------------
        // Sound
        // ------------------------------------
        mediaPlayer = MediaPlayer.create(this, R.raw.alarm);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(true);
            mediaPlayer.start();
        } else {
            Log.e(TAG, "MediaPlayer failed to initialize");
        }

        // ------------------------------------
        // Dismiss handling
        // ------------------------------------
        dismissButton.setOnClickListener(v -> dismissAlarm());

        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        dismissAlarm();
                    }
                }
        );
    }

    private void dismissAlarm() {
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
            } catch (IllegalStateException ignored) {}
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
