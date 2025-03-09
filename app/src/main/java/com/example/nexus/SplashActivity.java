package com.example.nexus;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        Button startButton = findViewById(R.id.startLinkButton);
        TextView introText = findViewById(R.id.introText);
        TextView welcomeText = findViewById(R.id.welcomeText);

        // Hide both texts initially
        introText.setVisibility(View.INVISIBLE);
        welcomeText.setVisibility(View.INVISIBLE);

        MediaPlayer welcomeAudio = MediaPlayer.create(this, R.raw.welcome_audio);

        startButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startButton.setVisibility(View.INVISIBLE);

                // Play audio and show first text at the SAME TIME
                introText.setVisibility(View.VISIBLE);
                welcomeAudio.start();

                // Show second text after 1.5s for a smoother transition
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        welcomeText.setVisibility(View.VISIBLE);
                    }
                }, 1500);

                // Transition to MainActivity when audio ends
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
                        startActivity(intent);
                        finish();
                    }
                }, welcomeAudio.getDuration());
            }
        });
    }
}
