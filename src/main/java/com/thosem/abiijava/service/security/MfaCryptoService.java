package com.thosem.abiijava.service.security;

import com.thosem.abiijava.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Service
public class MfaCryptoService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int NONCE_BYTES = 12;
    private final byte[] key;

    public MfaCryptoService(@Value("${app.security.mfa.encryption-key:}") String encodedKey) {
        try {
            key = encodedKey.isBlank() ? new byte[0] : decodeKey(encodedKey.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("MFA_ENCRYPTION_KEY must be Base64 URL encoded.", exception);
        }
        if (key.length != 0 && key.length != 32) {
            throw new IllegalStateException("MFA_ENCRYPTION_KEY must decode to exactly 32 bytes.");
        }
    }

    private byte[] decodeKey(String value) {
        try {
            return Base64.getUrlDecoder().decode(value);
        } catch (IllegalArgumentException ignored) {
            return Base64.getDecoder().decode(value);
        }
    }

    public String encrypt(String plaintext) {
        requireKey();
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            RANDOM.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, nonce));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] result = new byte[nonce.length + ciphertext.length];
            System.arraycopy(nonce, 0, result, 0, nonce.length);
            System.arraycopy(ciphertext, 0, result, nonce.length, ciphertext.length);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(result);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to protect the MFA secret.", exception);
        }
    }

    public String decrypt(String protectedValue) {
        requireKey();
        try {
            byte[] combined = Base64.getUrlDecoder().decode(protectedValue);
            if (combined.length <= NONCE_BYTES) throw new IllegalArgumentException("Invalid payload.");
            byte[] nonce = java.util.Arrays.copyOfRange(combined, 0, NONCE_BYTES);
            byte[] ciphertext = java.util.Arrays.copyOfRange(combined, NONCE_BYTES, combined.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(128, nonce));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to read the MFA secret.", exception);
        }
    }

    private void requireKey() {
        if (key.length == 0) {
            throw new BadRequestException(
                    "MFA is not configured. Set MFA_ENCRYPTION_KEY to a Base64 encoded 32-byte key.");
        }
    }
}
