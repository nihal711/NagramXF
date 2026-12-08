package com.exteragram.messenger.ai;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class AiSearchKeyStore {
    private static final String ALIAS = "ai_search_exa_key_v1";
    private static final int IV_LENGTH = 12;
    private static final int MAX_KEY_LENGTH = 256;
    private static final int MAX_FILE_LENGTH = 512;

    private AiSearchKeyStore() {}

    private static AtomicFile file(Context context) {
        return new AtomicFile(new File(context.getNoBackupFilesDir(), ALIAS));
    }

    public static boolean isConfigured(Context context) {
        return file(context).getBaseFile().isFile();
    }

    public static synchronized String read(Context context) throws GeneralSecurityException, IOException {
        byte[] bytes;
        try (var input = file(context).openRead()) {
            bytes = new byte[MAX_FILE_LENGTH];
            int length = 0;
            for (int read; length < bytes.length && (read = input.read(bytes, length, bytes.length - length)) > 0; ) {
                length += read;
            }
            if (length <= IV_LENGTH + 16 || length == bytes.length) {
                throw new IOException("Invalid search credential file");
            }
            SecretKey key = (SecretKey) keyStore().getKey(ALIAS, null);
            if (key == null) throw new GeneralSecurityException("Search credential key unavailable");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, bytes, 0, IV_LENGTH));
            return new String(cipher.doFinal(bytes, IV_LENGTH, length - IV_LENGTH), StandardCharsets.UTF_8);
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    public static boolean isValid(String value) {
        if (value == null || value.isEmpty() || value.length() > MAX_KEY_LENGTH) return false;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) < 0x21 || value.charAt(i) > 0x7e) return false;
        }
        return true;
    }

    public static synchronized void save(Context context, String value) throws GeneralSecurityException, IOException {
        if (!isValid(value)) throw new IllegalArgumentException("Invalid search credential");
        KeyStore store = keyStore();
        SecretKey key = (SecretKey) store.getKey(ALIAS, null);
        if (key == null) {
            KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            generator.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build());
            key = generator.generateKey();
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] iv = cipher.getIV();
        if (iv.length != IV_LENGTH) throw new GeneralSecurityException("Unexpected credential IV length");
        byte[] payload = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        AtomicFile storage = file(context);
        FileOutputStream output = storage.startWrite();
        try {
            output.write(iv);
            output.write(payload);
            storage.finishWrite(output);
        } catch (IOException e) {
            storage.failWrite(output);
            throw e;
        }
    }

    public static synchronized void clear(Context context) throws GeneralSecurityException, IOException {
        keyStore().deleteEntry(ALIAS);
        file(context).delete();
    }

    private static KeyStore keyStore() throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        return store;
    }
}
