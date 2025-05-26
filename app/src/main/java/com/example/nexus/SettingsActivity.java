package com.example.nexus;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Iterator;
import java.util.concurrent.Executor;

public class SettingsActivity extends AppCompatActivity {

    private Button setLockButton;
    private LinearLayout protectedSettingsContainer;
    private CheckBox fingerprintCheckbox;

    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String PIN_KEY = "PinCode";
    private static final String FINGERPRINT_ENABLED_KEY = "FingerprintEnabled";

    private static final int IMPORT_FILE_REQUEST_CODE = 101;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings_activity);

        setLockButton = findViewById(R.id.setlock);
        protectedSettingsContainer = findViewById(R.id.protectedSettingsContainer);
        fingerprintCheckbox = findViewById(R.id.fingerprintCheckbox);

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Load fingerprint checkbox state from prefs
        boolean fingerprintEnabled = sharedPreferences.getBoolean(FINGERPRINT_ENABLED_KEY, false);
        fingerprintCheckbox.setChecked(fingerprintEnabled);

        // Set listener on fingerprint checkbox to save preference
        fingerprintCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean(FINGERPRINT_ENABLED_KEY, isChecked).apply();
        });

        // Show container depending on whether PIN is set and verified
        if (isPinSet()) {
            // PIN is set, ask for authentication first
            promptForAuthentication();
        } else {
            // No PIN set, show container directly
            protectedSettingsContainer.setVisibility(View.VISIBLE);
        }

        // Clicking Set Lock will start PIN setup dialog
        setLockButton.setOnClickListener(v -> showPinSetupDialog());

        // Setup import/export buttons as before
        Button exportButton = findViewById(R.id.exportButton);
        Button importButton = findViewById(R.id.importButton);

        exportButton.setOnClickListener(v -> exportDatabase());
        importButton.setOnClickListener(v -> openFilePickerForImport());
    }

    private boolean isPinSet() {
        String pin = sharedPreferences.getString(PIN_KEY, "");
        return !pin.isEmpty();
    }

    private void promptForAuthentication() {
        // Hide container until auth passes
        protectedSettingsContainer.setVisibility(View.GONE);

        // Check if fingerprint enabled
        boolean fingerprintEnabled = sharedPreferences.getBoolean(FINGERPRINT_ENABLED_KEY, false);

        if (fingerprintEnabled) {
            // Use BiometricPrompt with fallback to PIN
            showBiometricPrompt();
        } else {
            // Just ask for PIN
            showPinAuthDialog();
        }
    }

    private void showBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        runOnUiThread(() -> {
                            Toast.makeText(SettingsActivity.this, "Authenticated with Fingerprint", Toast.LENGTH_SHORT).show();
                            protectedSettingsContainer.setVisibility(View.VISIBLE);
                        });
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        runOnUiThread(() -> {
                            if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                    || errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                                // User cancelled biometric, fallback to PIN dialog
                                showPinAuthDialog();
                            } else {
                                Toast.makeText(SettingsActivity.this, "Fingerprint error: " + errString, Toast.LENGTH_SHORT).show();
                                showPinAuthDialog();
                            }
                        });
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        runOnUiThread(() -> Toast.makeText(SettingsActivity.this, "Fingerprint not recognized", Toast.LENGTH_SHORT).show());
                    }
                });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Authenticate")
                .setSubtitle("Use fingerprint or enter PIN")
                .setNegativeButtonText("Use PIN")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void showPinAuthDialog() {
        final EditText pinInput = new EditText(this);
        pinInput.setHint("Enter PIN");

        new AlertDialog.Builder(this)
                .setTitle("Authentication Required")
                .setView(pinInput)
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {
                    String enteredPin = pinInput.getText().toString();
                    String savedPin = sharedPreferences.getString(PIN_KEY, "");
                    if (enteredPin.equals(savedPin)) {
                        Toast.makeText(this, "Authentication successful", Toast.LENGTH_SHORT).show();
                        protectedSettingsContainer.setVisibility(View.VISIBLE);
                    } else {
                        Toast.makeText(this, "Incorrect PIN. Try again.", Toast.LENGTH_SHORT).show();
                        showPinAuthDialog(); // retry until success
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    Toast.makeText(this, "Authentication cancelled", Toast.LENGTH_SHORT).show();
                    finish(); // close activity if auth cancelled
                })
                .show();
    }

    private void showPinSetupDialog() {
        final EditText pinInput = new EditText(this);
        pinInput.setHint("Enter new PIN");

        new AlertDialog.Builder(this)
                .setTitle("Set PIN")
                .setView(pinInput)
                .setCancelable(false)
                .setPositiveButton("Save", (dialog, which) -> {
                    String pin = pinInput.getText().toString();
                    if (!pin.isEmpty()) {
                        sharedPreferences.edit().putString(PIN_KEY, pin).apply();
                        Toast.makeText(this, "PIN Set Successfully", Toast.LENGTH_SHORT).show();
                        // After setting PIN, protect the container: hide it and require auth next time
                        protectedSettingsContainer.setVisibility(View.GONE);
                        // Prompt for authentication right away so user enters PIN now to unlock container
                        promptForAuthentication();
                    } else {
                        Toast.makeText(this, "PIN cannot be empty", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // --- Export & Import code remains the same ---
    private void exportDatabase() {
        try {
            JSONObject dbJson = new JSONObject();
            SQLiteDatabase db = new DatabaseHelper(this).getReadableDatabase();
            Cursor tableCursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null);

            while (tableCursor.moveToNext()) {
                String tableName = tableCursor.getString(0);
                if (tableName.equals("android_metadata") || tableName.equals("sqlite_sequence")) continue;

                JSONArray tableData = new JSONArray();
                Cursor cursor = db.rawQuery("SELECT * FROM " + tableName, null);

                while (cursor.moveToNext()) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < cursor.getColumnCount(); i++) {
                        row.put(cursor.getColumnName(i), cursor.getString(i));
                    }
                    tableData.put(row);
                }
                dbJson.put(tableName, tableData);
                cursor.close();
            }

            tableCursor.close();
            db.close();

            String fileName = "nexus_backup_" + System.currentTimeMillis() + ".json";
            File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File file = new File(downloadsDir, fileName);

            FileOutputStream fos = new FileOutputStream(file);
            fos.write(dbJson.toString().getBytes());
            fos.close();

            Toast.makeText(this, "Exported to Downloads/" + fileName, Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show();
        }
    }

    public void importDatabaseFromUri(Uri uri) {
        try {
            InputStream inputStream = getContentResolver().openInputStream(uri);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder builder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }

            JSONObject dbJson = new JSONObject(builder.toString());
            SQLiteDatabase db = new DatabaseHelper(this).getWritableDatabase();
            db.beginTransaction();

            Iterator<String> keys = dbJson.keys();
            while (keys.hasNext()) {
                String tableName = keys.next();
                JSONArray rows = dbJson.getJSONArray(tableName);

                db.delete(tableName, null, null); // Clear existing data

                for (int i = 0; i < rows.length(); i++) {
                    JSONObject row = rows.getJSONObject(i);
                    ContentValues values = new ContentValues();

                    Iterator<String> columns = row.keys();
                    while (columns.hasNext()) {
                        String column = columns.next();
                        values.put(column, row.getString(column));
                    }
                    db.insert(tableName, null, values);
                }
            }

            db.setTransactionSuccessful();
            db.endTransaction();
            db.close();

            Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Import failed", Toast.LENGTH_SHORT).show();
        }
    }

    public void openFilePickerForImport() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/json");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, IMPORT_FILE_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMPORT_FILE_REQUEST_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                Uri uri = data.getData();
                importDatabaseFromUri(uri);
            }
        }
    }
}
