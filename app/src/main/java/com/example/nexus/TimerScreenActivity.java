package com.example.nexus;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;

public class TimerScreenActivity extends AppCompatActivity {
    private TextView timerText;
    private EditText timerInput;
    private Button startButton, stopButton;
    private CountDownTimer countDownTimer;
    private boolean isRunning = false;
    private long timeLeftInMillis; // Time left in milliseconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_timer_screen);

        timerText = findViewById(R.id.timerText);
        timerInput = findViewById(R.id.timerInput);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);

        startButton.setOnClickListener(v -> startTimer());
        stopButton.setOnClickListener(v -> stopTimer());
    }

    private void startTimer() {
        if (isRunning) return;

        String input = timerInput.getText().toString();
        if (input.isEmpty()) {
            timerText.setText("Enter time in seconds!");
            return;
        }

        timeLeftInMillis = Integer.parseInt(input) * 1000; // Convert to milliseconds

        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateTimerText();
            }

            @Override
            public void onFinish() {
                isRunning = false;
                timerText.setText("Time's Up!");
            }
        }.start();

        isRunning = true;
    }

    private void stopTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            isRunning = false;
            timerText.setText("Timer Stopped");
        }
    }

    private void updateTimerText() {
        int seconds = (int) (timeLeftInMillis / 1000);
        timerText.setText("Time Left: " + seconds + "s");
    }
}
