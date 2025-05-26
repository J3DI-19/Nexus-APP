package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;

import androidx.appcompat.app.AppCompatActivity;

public class AuthFailActivity extends AppCompatActivity {

    private MediaPlayer player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_fail);

        // Step 1: Play authfail.mp3
        player = MediaPlayer.create(this, R.raw.authfail);
        player.setOnCompletionListener(mp -> {
            mp.release();

            // Step 2: Play safetyalert.mp3 for 10 seconds
            player = MediaPlayer.create(this, R.raw.safetyalert);
            player.start();

            // Step 3: Quit after 10 seconds
            new Handler().postDelayed(() -> {
                player.release();
                finishAffinity(); // Close all activities
                System.exit(0);
            }, 10000); // 10 seconds
        });

        player.start();
    }

    @Override
    protected void onDestroy() {
        if (player != null) player.release();
        super.onDestroy();
    }
}
