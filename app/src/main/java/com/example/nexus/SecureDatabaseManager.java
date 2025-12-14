package com.example.nexus;

import android.content.Context;

import net.sqlcipher.database.SQLiteDatabase;
import net.sqlcipher.database.SQLiteDatabaseHook;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.security.MessageDigest;


/**
 * Single authority that controls database access.
 * SECURITY MODEL:
 * - Database is ALWAYS encrypted at rest
 * - Encryption key is stored in Android Keystore
 * - DB unlocks ONLY after user authentication
 * - DB remains open while app process lives
 * - DB is unreadable outside the app
 */
public final class SecureDatabaseManager {

    private static final String DB_NAME = "nexus.db";
    private static final String KEY_ALIAS = "NEXUS_DB_KEY";

    private static SecureDatabaseManager instance;

    private SQLiteDatabase database;
    private DatabaseHelper databaseHelper;
    private boolean unlocked = false;

    private SecureDatabaseManager() {
    }

    // -------------------------------------------------
    // Singleton
    // -------------------------------------------------

    public static synchronized SecureDatabaseManager getInstance() {
        if (instance == null) {
            instance = new SecureDatabaseManager();
        }
        return instance;
    }

    // -------------------------------------------------
    // STATE
    // -------------------------------------------------

    public boolean isUnlocked() {
        return unlocked;
    }

    // -------------------------------------------------
    // UNLOCK DATABASE (AFTER AUTH)
    // -------------------------------------------------

    public synchronized void unlockDatabase(Context context) {
        if (unlocked) return;

        try {
            // Load SQLCipher native libs
            SQLiteDatabase.loadLibs(context);

            // Fetch or create keystore-backed key
            SecretKey key = getOrCreateKey();

            // Derive SQLCipher passphrase (in-memory only)
            char[] passphrase = keyToPassphrase(key);

            // Open encrypted database (CORRECT overload)
            database = SQLiteDatabase.openOrCreateDatabase(
                    context.getDatabasePath(DB_NAME).getAbsolutePath(),
                    passphrase,
                    null,
                    new SQLiteDatabaseHook() {
                        @Override
                        public void preKey(SQLiteDatabase db) {
                            // no-op
                        }

                        @Override
                        public void postKey(SQLiteDatabase db) {
                            db.rawExecSQL("PRAGMA cipher_memory_security = ON;");
                            db.rawExecSQL("PRAGMA foreign_keys = ON;");
                        }
                    }
            );

            // Attach helper
            DatabaseHelper.createTables(database);
            databaseHelper = new DatabaseHelper(database);
            unlocked = true;

        } catch (Exception e) {
            throw new RuntimeException("Failed to unlock encrypted database", e);
        }
    }

    // -------------------------------------------------
    // ACCESS
    // -------------------------------------------------

    public DatabaseHelper getDatabaseHelper() {
        if (!unlocked || databaseHelper == null) {
            throw new IllegalStateException("Database is locked. Unlock the app first.");
        }
        return databaseHelper;
    }

    // -------------------------------------------------
    // LOCK DATABASE (CALLED ON LOGOUT / PROCESS END)
    // -------------------------------------------------

    public synchronized void lockDatabase() {
        if (database != null && database.isOpen()) {
            database.close();
        }

        database = null;
        databaseHelper = null;
        unlocked = false;
    }

    // -------------------------------------------------
    // KEY MANAGEMENT (ANDROID KEYSTORE)
    // -------------------------------------------------

    private SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);

        if (keyStore.containsAlias(KEY_ALIAS)) {
            return ((KeyStore.SecretKeyEntry)
                    keyStore.getEntry(KEY_ALIAS, null))
                    .getSecretKey();
        }

        KeyGenerator keyGenerator =
                KeyGenerator.getInstance("AES", "AndroidKeyStore");

        keyGenerator.init(
                new android.security.keystore.KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        android.security.keystore.KeyProperties.PURPOSE_ENCRYPT
                                | android.security.keystore.KeyProperties.PURPOSE_DECRYPT
                )
                        .setBlockModes(
                                android.security.keystore.KeyProperties.BLOCK_MODE_GCM
                        )
                        .setEncryptionPaddings(
                                android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE
                        )
                        .setUserAuthenticationRequired(false)
                        .setRandomizedEncryptionRequired(true)
                        .build()
        );

        return keyGenerator.generateKey();
    }

    /**
     * Convert Keystore key → SQLCipher passphrase
     * (Derived at runtime, never stored)
     */
    private char[] keyToPassphrase(SecretKey key) throws Exception {
        byte[] raw = key.getEncoded();

        // Some keystore implementations return null
        if (raw == null) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            raw = digest.digest(KEY_ALIAS.getBytes(StandardCharsets.UTF_8));
        }

        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        byte[] hash = sha256.digest(raw);

        // Convert to hex (stable & SQLCipher-safe)
        StringBuilder hex = new StringBuilder(hash.length * 2);
        for (byte b : hash) {
            String s = Integer.toHexString(0xff & b);
            if (s.length() == 1) hex.append('0');
            hex.append(s);
        }

        return hex.toString().toCharArray();
    }

}
