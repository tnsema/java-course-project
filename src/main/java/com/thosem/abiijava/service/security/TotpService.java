package com.thosem.abiijava.service.security;

import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

@Service
public class TotpService {
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long PERIOD_SECONDS = 30;

    public String generateSecret() {
        byte[] bytes = new byte[20];
        RANDOM.nextBytes(bytes);
        return base32Encode(bytes);
    }

    public Verification verify(String secret, String suppliedCode, Instant now, Long lastUsedStep) {
        if (suppliedCode == null || !suppliedCode.matches("\\d{6}")) return Verification.invalidResult();
        long currentStep = now.getEpochSecond() / PERIOD_SECONDS;
        for (long step = currentStep - 1; step <= currentStep + 1; step++) {
            if (constantTimeEquals(codeForStep(secret, step), suppliedCode)) {
                if (lastUsedStep != null && step <= lastUsedStep) return Verification.replayedResult();
                return Verification.validResult(step);
            }
        }
        return Verification.invalidResult();
    }

    String codeForStep(String secret, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(base32Decode(secret), "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = hash[hash.length - 1] & 0x0f;
            int binary = ((hash[offset] & 0x7f) << 24)
                    | ((hash[offset + 1] & 0xff) << 16)
                    | ((hash[offset + 2] & 0xff) << 8)
                    | (hash[offset + 3] & 0xff);
            return "%06d".formatted(binary % 1_000_000);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to calculate authenticator code.", exception);
        }
    }

    private boolean constantTimeEquals(String expected, String actual) {
        return java.security.MessageDigest.isEqual(
                expected.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                actual.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    private String base32Encode(byte[] input) {
        StringBuilder result = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte value : input) {
            buffer = (buffer << 8) | (value & 0xff);
            bits += 8;
            while (bits >= 5) {
                result.append(ALPHABET.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) result.append(ALPHABET.charAt((buffer << (5 - bits)) & 31));
        return result.toString();
    }

    private byte[] base32Decode(String value) {
        String normalized = value.replace("=", "").replace(" ", "").toUpperCase(Locale.ROOT);
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        int buffer = 0;
        int bits = 0;
        for (char character : normalized.toCharArray()) {
            int index = ALPHABET.indexOf(character);
            if (index < 0) throw new IllegalArgumentException("Invalid Base32 secret.");
            buffer = (buffer << 5) | index;
            bits += 5;
            if (bits >= 8) {
                output.write((buffer >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }
        return output.toByteArray();
    }

    public record Verification(boolean valid, boolean replayed, long timeStep) {
        static Verification validResult(long step) { return new Verification(true, false, step); }
        static Verification replayedResult() { return new Verification(false, true, -1); }
        static Verification invalidResult() { return new Verification(false, false, -1); }
    }
}
