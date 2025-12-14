package com.example.nexus;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.security.spec.KeySpec;
import java.util.Arrays;

public final class ExportCrypto {

    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 12;
    private static final int ITERATIONS = 100_000;
    private static final int KEY_LEN = 256;

    private ExportCrypto() {}

    // ---------------------------------
    // ENCRYPT
    // ---------------------------------
    public static byte[] encrypt(byte[] data, char[] password) throws Exception {

        byte[] salt = SecureRandom.getInstanceStrong().generateSeed(SALT_LEN);
        SecretKey key = deriveKey(password, salt);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        byte[] iv = SecureRandom.getInstanceStrong().generateSeed(IV_LEN);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));

        byte[] encrypted = cipher.doFinal(data);

        byte[] out = new byte[salt.length + iv.length + encrypted.length];
        System.arraycopy(salt, 0, out, 0, salt.length);
        System.arraycopy(iv, 0, out, salt.length, iv.length);
        System.arraycopy(encrypted, 0, out, salt.length + iv.length, encrypted.length);

        return out;
    }

    // ---------------------------------
    // DECRYPT
    // ---------------------------------
    public static byte[] decrypt(byte[] data, char[] password) throws Exception {

        byte[] salt = Arrays.copyOfRange(data, 0, SALT_LEN);
        byte[] iv = Arrays.copyOfRange(data, SALT_LEN, SALT_LEN + IV_LEN);
        byte[] encrypted = Arrays.copyOfRange(data, SALT_LEN + IV_LEN, data.length);

        SecretKey key = deriveKey(password, salt);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));

        return cipher.doFinal(encrypted);
    }

    private static SecretKey deriveKey(char[] password, byte[] salt) throws Exception {
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LEN);
        return new SecretKeySpec(f.generateSecret(spec).getEncoded(), "AES");
    }
}
