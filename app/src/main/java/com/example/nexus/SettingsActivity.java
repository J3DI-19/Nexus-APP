package com.example.nexus;


import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.hardware.biometrics.BiometricPrompt;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Iterator;

public class SettingsActivity extends AppCompatActivity {

    private Button lockButton;
    private LinearLayout protectedSettingsContainer;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "AppPrefs";
    private static final String PIN_KEY = "PinCode";
    private static final int IMPORT_FILE_REQUEST_CODE = 101;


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

        Button exportButton = findViewById(R.id.exportButton);
        Button importButton = findViewById(R.id.importButton);

        exportButton.setOnClickListener(v -> exportDatabase());
        importButton.setOnClickListener(v -> openFilePickerForImport());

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

    // We have the import and export functions here.

    public void exportDatabase() {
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

            // Save JSON to Downloads folder
            String fileName = "nexus_backup.json";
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


    //uri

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



    //file picker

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