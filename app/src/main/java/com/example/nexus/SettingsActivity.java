package com.example.nexus;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import net.sqlcipher.database.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Iterator;
import java.util.concurrent.Executor;

import javax.crypto.AEADBadTagException;

public class SettingsActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "AppPrefs";
    private static final String PIN_KEY = "PinCode";
    private static final String APP_LOCK_KEY = "AppLockEnabled";
    private static final String FINGERPRINT_KEY = "FingerprintEnabled";
    private static final int IMPORT_FILE_REQUEST_CODE = 101;
    private static final int MAX_PIN_ATTEMPTS = 3;

    private int pinAttempts = 0;

    private CheckBox appLockCheckbox;
    private CheckBox fingerprintCheckbox;
    private LinearLayout protectedContainer;
    private SharedPreferences prefs;

    // -------------------------------------------------
    // LIFECYCLE
    // -------------------------------------------------

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings_activity);

        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        appLockCheckbox = findViewById(R.id.appLockCheckbox);
        fingerprintCheckbox = findViewById(R.id.fingerprintCheckbox);
        protectedContainer = findViewById(R.id.protectedSettingsContainer);

        Button setPinButton = findViewById(R.id.setlock);
        Button exportButton = findViewById(R.id.exportButton);
        Button importButton = findViewById(R.id.importButton);

        setupAppLock();
        setupFingerprint();
        authenticateIfNeeded();

        setPinButton.setOnClickListener(v -> showPinSetupDialog());
        exportButton.setOnClickListener(v -> exportDatabase());
        importButton.setOnClickListener(v -> openFilePicker());
    }

    // -------------------------------------------------
    // AUTHENTICATION
    // -------------------------------------------------

    private void authenticateIfNeeded() {
        if (isPinSet()) {
            protectedContainer.setVisibility(View.GONE);
            if (prefs.getBoolean(FINGERPRINT_KEY, false)) {
                showBiometricPrompt();
            } else {
                showPinAuthDialog();
            }
        } else {
            protectedContainer.setVisibility(View.VISIBLE);
        }
    }

    private void showBiometricPrompt() {
        Executor executor = ContextCompat.getMainExecutor(this);

        BiometricPrompt prompt =
                new BiometricPrompt(this, executor,
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(
                                    BiometricPrompt.AuthenticationResult result) {
                                runOnUiThread(() ->
                                        protectedContainer.setVisibility(View.VISIBLE));
                            }

                            @Override
                            public void onAuthenticationError(
                                    int errorCode, CharSequence errString) {
                                runOnUiThread(SettingsActivity.this::showPinAuthDialog);
                            }
                        });

        BiometricPrompt.PromptInfo info =
                new BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Authenticate")
                        .setSubtitle("Use fingerprint or PIN")
                        .setNegativeButtonText("Use PIN")
                        .build();

        prompt.authenticate(info);
    }

    private void showPinAuthDialog() {
        EditText pinInput = new EditText(this);
        pinInput.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        new AlertDialog.Builder(this)
                .setTitle("Enter PIN")
                .setView(pinInput)
                .setCancelable(false)
                .setPositiveButton("OK", (d, w) -> {
                    String entered = hashPin(pinInput.getText().toString());
                    String stored = prefs.getString(PIN_KEY, "");

                    if (entered.equals(stored)) {
                        pinAttempts = 0;
                        protectedContainer.setVisibility(View.VISIBLE);
                    } else {
                        pinAttempts++;
                        if (pinAttempts >= MAX_PIN_ATTEMPTS) {
                            finish();
                        } else {
                            showPinAuthDialog();
                        }
                    }
                })
                .setNegativeButton("Cancel", (d, w) -> finish())
                .show();
    }

    // -------------------------------------------------
    // PIN SETUP
    // -------------------------------------------------

    private void showPinSetupDialog() {
        EditText pinInput = new EditText(this);
        pinInput.setInputType(
                InputType.TYPE_CLASS_NUMBER |
                        InputType.TYPE_NUMBER_VARIATION_PASSWORD
        );

        new AlertDialog.Builder(this)
                .setTitle("Set PIN")
                .setView(pinInput)
                .setPositiveButton("Save", (d, w) -> {
                    String pin = pinInput.getText().toString();
                    if (!pin.isEmpty()) {
                        prefs.edit()
                                .putString(PIN_KEY, hashPin(pin))
                                .apply();
                        authenticateIfNeeded();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private boolean isPinSet() {
        return !prefs.getString(PIN_KEY, "").isEmpty();
    }

    // -------------------------------------------------
    // TOGGLES
    // -------------------------------------------------

    private void setupAppLock() {
        appLockCheckbox.setChecked(prefs.getBoolean(APP_LOCK_KEY, false));
        appLockCheckbox.setOnCheckedChangeListener(
                (b, checked) -> prefs.edit().putBoolean(APP_LOCK_KEY, checked).apply()
        );
    }

    private void setupFingerprint() {
        BiometricManager bm = BiometricManager.from(this);
        boolean supported =
                bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                        == BiometricManager.BIOMETRIC_SUCCESS;

        fingerprintCheckbox.setEnabled(supported);
        fingerprintCheckbox.setChecked(
                supported && prefs.getBoolean(FINGERPRINT_KEY, false)
        );

        fingerprintCheckbox.setOnCheckedChangeListener(
                (b, checked) -> prefs.edit().putBoolean(FINGERPRINT_KEY, checked).apply()
        );
    }

    // -------------------------------------------------
    // EXPORT / IMPORT (SECURE)
    // -------------------------------------------------

    private void exportDatabase() {

        EditText keyInput = new EditText(this);
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Export Encryption Key")
                .setMessage("This key is required to import the backup.")
                .setView(keyInput)
                .setPositiveButton("Export", (d, w) -> {
                    String key = keyInput.getText().toString();
                    if (key.isEmpty()) {
                        Toast.makeText(this, "Key cannot be empty", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    doEncryptedExport(key.toCharArray());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void doEncryptedExport(char[] key) {
        try {
            SQLiteDatabase db =
                    SecureDatabaseManager.getInstance()
                            .getDatabaseHelper()
                            .getDb();

            JSONObject root = new JSONObject();
            Cursor tables =
                    db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null);

            while (tables.moveToNext()) {
                String table = tables.getString(0);
                if (table.equals("sqlite_sequence")) continue;

                JSONArray rows = new JSONArray();
                Cursor c = db.rawQuery("SELECT * FROM " + table, null);

                while (c.moveToNext()) {
                    JSONObject row = new JSONObject();
                    for (int i = 0; i < c.getColumnCount(); i++) {
                        row.put(c.getColumnName(i), c.getString(i));
                    }
                    rows.put(row);
                }
                c.close();
                root.put(table, rows);
            }
            tables.close();

            byte[] encrypted =
                    ExportCrypto.encrypt(root.toString().getBytes(), key);

            File dir = getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            File out = new File(dir, "nexus_backup.enc");

            try (FileOutputStream fos = new FileOutputStream(out)) {
                fos.write(encrypted);
            }

            Toast.makeText(this, "Encrypted export successful", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show();
        }
    }


    private void openFilePicker() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("application/json");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, IMPORT_FILE_REQUEST_CODE);
    }

    @Override
    protected void onActivityResult(int code, int result, @Nullable Intent data) {
        super.onActivityResult(code, result, data);
        if (code == IMPORT_FILE_REQUEST_CODE && result == RESULT_OK && data != null) {
            importDatabase(data.getData());
        }
    }

    private void importDatabase(Uri uri) {

        EditText keyInput = new EditText(this);
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

        new AlertDialog.Builder(this)
                .setTitle("Import Decryption Key")
                .setView(keyInput)
                .setPositiveButton("Import", (d, w) -> {
                    String key = keyInput.getText().toString();
                    if (key.isEmpty()) {
                        Toast.makeText(this, "Key required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    doEncryptedImport(uri, key.toCharArray());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void doEncryptedImport(Uri uri, char[] key) {

        try {
            InputStream in = getContentResolver().openInputStream(uri);
            byte[] data = readAll(in);
            in.close();

            byte[] json =
                    ExportCrypto.decrypt(data, key);

            JSONObject root = new JSONObject(new String(json));

            SQLiteDatabase db =
                    SecureDatabaseManager.getInstance()
                            .getDatabaseHelper()
                            .getDb();

            db.beginTransaction();

            Iterator<String> keys = root.keys();
            while (keys.hasNext()) {
                String table = keys.next();
                JSONArray rows = root.getJSONArray(table);

                db.delete(table, null, null);

                for (int i = 0; i < rows.length(); i++) {
                    JSONObject row = rows.getJSONObject(i);
                    ContentValues v = new ContentValues();
                    Iterator<String> cols = row.keys();
                    while (cols.hasNext()) {
                        String col = cols.next();
                        v.put(col, row.getString(col));
                    }
                    db.insert(table, null, v);
                }
            }

            db.setTransactionSuccessful();
            db.endTransaction();

            Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show();

        } catch (AEADBadTagException e) {
            Toast.makeText(this, "Wrong key", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Import failed", Toast.LENGTH_SHORT).show();
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] tmp = new byte[4096];
        int read;
        while ((read = in.read(tmp)) != -1) {
            buffer.write(tmp, 0, read);
        }
        return buffer.toByteArray();
    }

    // -------------------------------------------------
    // HASHING
    // -------------------------------------------------

    private String hashPin(String pin) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest(pin.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
