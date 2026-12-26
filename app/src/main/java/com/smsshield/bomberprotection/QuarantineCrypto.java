package com.smsshield.bomberprotection;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Versioned authenticated storage for message bodies held outside the system SMS inbox. */
final class QuarantineCrypto {
    enum RecordType { ATTACK_LOG, DELIVERY_JOURNAL }

    interface KeySource {
        SecretKey getKey(boolean create) throws Exception;
    }

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "bomber_protection_quarantine_aes_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String PREFIX = "enc_v1";
    private static final KeySource ANDROID_KEYS = QuarantineCrypto::keystoreKey;
    private static volatile KeySource keySource = ANDROID_KEYS;

    private QuarantineCrypto() {}

    static String encrypt(RecordType type, String sender, long timestamp, String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            return "";
        }
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, keySource.getKey(true));
            cipher.updateAAD(context(type, sender, timestamp));
            return PREFIX + ":" + Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + ":"
                + Base64.encodeToString(cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
        } catch (Exception failure) {
            throw new IllegalStateException("Message body encryption unavailable", failure);
        }
    }

    static String decrypt(RecordType type, String sender, long timestamp, String stored) {
        if (stored.isEmpty()) {
            return "";
        }
        try {
            String[] parts = stored.split(":", -1);
            if (parts.length != 3 || !PREFIX.equals(parts[0])) {
                throw new GeneralSecurityException("Unsupported message body format");
            }
            byte[] iv = Base64.decode(parts[1], Base64.NO_WRAP);
            byte[] ciphertext = Base64.decode(parts[2], Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, keySource.getKey(false), new GCMParameterSpec(128, iv));
            cipher.updateAAD(context(type, sender, timestamp));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception failure) {
            throw new IllegalStateException("Message body cannot be recovered", failure);
        }
    }

    private static byte[] context(RecordType type, String sender, long timestamp) {
        return (PREFIX + "\n" + type.name() + "\n" + timestamp + "\n" + sender)
            .getBytes(StandardCharsets.UTF_8);
    }

    private static synchronized SecretKey keystoreKey(boolean create) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
        keyStore.load(null);
        if (keyStore.containsAlias(KEY_ALIAS)) {
            KeyStore.Entry entry = keyStore.getEntry(KEY_ALIAS, null);
            if (entry instanceof KeyStore.SecretKeyEntry) {
                return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
            }
            throw new GeneralSecurityException("Unexpected quarantine key type");
        }
        if (!create) {
            throw new GeneralSecurityException("Quarantine key unavailable");
        }

        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        generator.init(new KeyGenParameterSpec.Builder(
            KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build());
        return generator.generateKey();
    }

    static void setKeySourceForTest(KeySource source) {
        keySource = source == null ? ANDROID_KEYS : source;
    }

    static synchronized boolean deleteKeyAfterErase() {
        if (keySource != ANDROID_KEYS) {
            return true;
        }
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER);
            keyStore.load(null);
            keyStore.deleteEntry(KEY_ALIAS);
            return true;
        } catch (Exception unavailable) {
            return false;
        }
    }
}
