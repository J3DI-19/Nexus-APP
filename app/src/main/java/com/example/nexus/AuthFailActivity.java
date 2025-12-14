package com.example.nexus;

import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

public class AuthFailActivity extends AppCompatActivity {

    private MediaPlayer player;
    private Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_auth_fail);

        playAuthFail();
    }

    private void playAuthFail() {
        player = MediaPlayer.create(this, R.raw.authfail);
        player.setOnCompletionListener(mp -> {
            releasePlayer();
            playSafetyAlert();
        });
        player.start();
    }

    private void playSafetyAlert() {
        player = MediaPlayer.create(this, R.raw.safetyalert);
        player.start();

        handler.postDelayed(() -> {
            releasePlayer();
            finishAffinity(); // Clean app exit
        }, 10_000);
    }

    private void releasePlayer() {
        if (player != null) {
            if (player.isPlaying()) {
                player.stop();
            }
            player.release();
            player = null;
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        super.onDestroy();
    }
}
