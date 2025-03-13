package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;

public class AlarmScreenActivity extends AppCompatActivity {
    private MediaPlayer mediaPlayer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alarm_screen);

        // Set the image dynamically
        ImageView alarmImage = findViewById(R.id.alarmImage);
        alarmImage.setImageResource(R.drawable.alarm); // Ensure the image is in res/drawable

        // Start playing alarm sound
        mediaPlayer = MediaPlayer.create(this, R.raw.yo_phone_linging);
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(false);
            mediaPlayer.start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }
    }
}
