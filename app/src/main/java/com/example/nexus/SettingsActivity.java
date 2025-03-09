package com.example.nexus;


import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.hardware.fingerprint.FingerprintManagerCompat;
import androidx.core.os.CancellationSignal;

public class SettingsActivity extends AppCompatActivity {

    private Button lockButton;
    private LinearLayout protectedSettingsContainer;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String PIN_KEY = "PinCode";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings_activity);

        lockButton = findViewById(R.id.lockButton);
        protectedSettingsContainer = findViewById(R.id.protectedSettingsContainer);

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        lockButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                authenticateUser();
            }
        });
    }

    private void authenticateUser() {
        String savedPin = sharedPreferences.getString(PIN_KEY, "");
        if (savedPin.isEmpty()) {
            showPinSetupDialog();
        } else {
            showPinEntryDialog();
        }
    }

    private void showPinSetupDialog() {
        final EditText pinInput = new EditText(this);
        pinInput.setHint("Enter new PIN");

        new AlertDialog.Builder(this)
                .setTitle("Set PIN")
                .setView(pinInput)
                .setPositiveButton("Save", (dialog, which) -> {
                    String pin = pinInput.getText().toString();
                    if (!pin.isEmpty()) {
                        sharedPreferences.edit().putString(PIN_KEY, pin).apply();
                        Toast.makeText(this, "PIN Set Successfully", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPinEntryDialog() {
        final EditText pinInput = new EditText(this);
        pinInput.setHint("Enter PIN");

        new AlertDialog.Builder(this)
                .setTitle("Unlock Settings")
                .setView(pinInput)
                .setPositiveButton("Unlock", (dialog, which) -> {
                    String enteredPin = pinInput.getText().toString();
                    String savedPin = sharedPreferences.getString(PIN_KEY, "");
                    if (enteredPin.equals(savedPin)) {
                        unlockSettings();
                    } else {
                        Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void unlockSettings() {
        protectedSettingsContainer.setVisibility(View.VISIBLE);
        lockButton.setVisibility(View.GONE);
    }
}