package com.example.nexus;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.media.MediaPlayer;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.Executor;

public class SplashActivity extends AppCompatActivity {
    private static final int SPLASH_TIME = 60000;
    private MediaPlayer welcomeAudio;

    private int pinAttempts = 0;
    private int fingerprintAttempts = 0;
    private static final int MAX_ATTEMPTS = 3;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        Button startButton = findViewById(R.id.startLinkButton);
        TextView introText = findViewById(R.id.introText);
        TextView welcomeText = findViewById(R.id.welcomeText);

        // Hide texts initially
        introText.setVisibility(View.INVISIBLE);
        welcomeText.setVisibility(View.INVISIBLE);

        welcomeAudio = MediaPlayer.create(this, R.raw.welcome_audio);

        // Close splash after max timeout (failsafe)
        new Handler().postDelayed(() -> {
            if (welcomeAudio != null && welcomeAudio.isPlaying()) {
                welcomeAudio.stop();
                welcomeAudio.release();
            }
            finish();
        }, SPLASH_TIME);

        startButton.setOnClickListener(v -> {
            startButton.setVisibility(View.INVISIBLE);
            SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
            boolean isAppLockEnabled = prefs.getBoolean("AppLockEnabled", false);
            boolean isFingerprintEnabled = prefs.getBoolean("FingerprintEnabled", false);

            if (isAppLockEnabled && isPinSet()) {
                if (isFingerprintEnabled) {
                    authenticateUser(() -> playIntroAndTransition(introText, welcomeText));
                } else {
                    promptForPin(() -> playIntroAndTransition(introText, welcomeText));
                }
            } else {
                playIntroAndTransition(introText, welcomeText);
            }
        });
    }

    private void playIntroAndTransition(TextView introText, TextView welcomeText) {
        introText.setVisibility(View.VISIBLE);
        welcomeAudio.start();

        new Handler().postDelayed(() -> welcomeText.setVisibility(View.VISIBLE), 1500);

        new Handler().postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, MainActivity.class);
            startActivity(intent);
            finish();
        }, welcomeAudio.getDuration());
    }

    // Copied & adapted from settings logic:
    private void authenticateUser(Runnable onSuccess) {
        Executor executor = ContextCompat.getMainExecutor(this);

        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        fingerprintAttempts = 0;
                        runOnUiThread(onSuccess);
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                            promptForPin(onSuccess);
                        } else {
                            fingerprintAttempts++;
                            if (fingerprintAttempts >= MAX_ATTEMPTS) {
                                launchAuthFail();
                            } else {
                                showPopup("Invalid fingerprint. Try again.");
                                authenticateUser(onSuccess);
                            }
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        fingerprintAttempts++;
                        if (fingerprintAttempts >= MAX_ATTEMPTS) {
                            runOnUiThread(() -> launchAuthFail());
                        } else {
                            runOnUiThread(() -> showPopup("Invalid fingerprint. Try again."));
                        }
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("App Lock")
                .setSubtitle("Use fingerprint or enter your PIN")
                .setNegativeButtonText("Use PIN")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }


    private void launchAuthFail() {
        Intent intent = new Intent(SplashActivity.this, AuthFailActivity.class);
        startActivity(intent);
        finish();
    }

    private boolean isPinSet() {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        String storedPin = prefs.getString("PinCode", null);
        return storedPin != null && !storedPin.isEmpty();
    }

    private void promptForPin(Runnable onSuccess) {
        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        String correctHashedPin = prefs.getString("PinCode", null);

        if (correctHashedPin == null) {
            onSuccess.run(); // No PIN set
            return;
        }

        showPinDialog(onSuccess, correctHashedPin);
    }

    private void showPinDialog(Runnable onSuccess, String correctHashedPin) {
        final EditText pinInput = new EditText(this);
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Enter PIN")
                .setView(pinInput)
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {
                    String enteredPin = pinInput.getText().toString();
                    String hashedPin = hashPin(enteredPin);
                    if (hashedPin.equals(correctHashedPin)) {
                        pinAttempts = 0;
                        onSuccess.run();
                    } else {
                        pinAttempts++;
                        if (pinAttempts >= MAX_ATTEMPTS) {
                            launchAuthFail();
                        } else {
                            showPopup("Invalid PIN. Try again.");
                            showPinDialog(onSuccess, correctHashedPin);
                        }
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> launchAuthFail())
                .show();
    }



    private String hashPin(String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(pin.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    private void showPopup(String message) {
        runOnUiThread(() -> new AlertDialog.Builder(SplashActivity.this)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show());
    }

}
