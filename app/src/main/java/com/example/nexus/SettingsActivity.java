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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.concurrent.Executor;

public class SettingsActivity extends AppCompatActivity {

    private static final String APP_LOCK_ENABLED_KEY = "AppLockEnabled";
    private CheckBox appLockCheckbox;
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
        appLockCheckbox = findViewById(R.id.appLockCheckbox);

        sharedPreferences = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);

        // Fingerprint toggle
        boolean fingerprintEnabled = sharedPreferences.getBoolean(FINGERPRINT_ENABLED_KEY, false);
        fingerprintCheckbox.setChecked(fingerprintEnabled);
        fingerprintCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean(FINGERPRINT_ENABLED_KEY, isChecked).apply();
        });

        // App Lock toggle
        boolean appLockEnabled = sharedPreferences.getBoolean("AppLockEnabled", false);
        appLockCheckbox.setChecked(appLockEnabled);
        appLockCheckbox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sharedPreferences.edit().putBoolean("AppLockEnabled", isChecked).apply();
            Toast.makeText(this, "App Lock " + (isChecked ? "Enabled" : "Disabled"), Toast.LENGTH_SHORT).show();
        });

        if (isPinSet()) {
            promptForAuthentication();
        } else {
            protectedSettingsContainer.setVisibility(View.VISIBLE);
        }

        setLockButton.setOnClickListener(v -> showPinSetupDialog());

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
        protectedSettingsContainer.setVisibility(View.GONE);
        boolean fingerprintEnabled = sharedPreferences.getBoolean(FINGERPRINT_ENABLED_KEY, false);

        if (fingerprintEnabled) {
            showBiometricPrompt();
        } else {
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
                            if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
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
                    String hashedEnteredPin = hashPin(enteredPin);
                    String savedHashedPin = sharedPreferences.getString(PIN_KEY, "");

                    if (hashedEnteredPin.equals(savedHashedPin)) {
                        Toast.makeText(this, "Authentication successful", Toast.LENGTH_SHORT).show();
                        protectedSettingsContainer.setVisibility(View.VISIBLE);
                    } else {
                        Toast.makeText(this, "Incorrect PIN. Try again.", Toast.LENGTH_SHORT).show();
                        showPinAuthDialog();
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    Toast.makeText(this, "Authentication cancelled", Toast.LENGTH_SHORT).show();
                    finish();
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
                        String hashedPin = hashPin(pin);
                        sharedPreferences.edit().putString(PIN_KEY, hashedPin).apply();
                        Toast.makeText(this, "PIN Set Successfully", Toast.LENGTH_SHORT).show();
                        protectedSettingsContainer.setVisibility(View.GONE);
                        promptForAuthentication();
                    } else {
                        Toast.makeText(this, "PIN cannot be empty", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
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

    // --- Export & Import logic unchanged ---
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

                db.delete(tableName, null, null);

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
