package com.thosem.abiijava.service.security;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;

class TotpSecurityTests {
    private final TotpService totp = new TotpService();

    @Test
    void matchesRfc6238VectorUsingSixDigits() {
        String rfcSecret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";
        var result = totp.verify(rfcSecret, "287082", Instant.ofEpochSecond(59), null);
        assertTrue(result.valid());
        assertEquals(1, result.timeStep());
    }

    @Test
    void rejectsReplayedAndMalformedCodes() {
        String secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";
        assertTrue(totp.verify(secret, "287082", Instant.ofEpochSecond(59), 1L).replayed());
        assertFalse(totp.verify(secret, "12345", Instant.ofEpochSecond(59), null).valid());
        assertFalse(totp.verify(secret, "abcdef", Instant.ofEpochSecond(59), null).valid());
    }

    @Test
    void encryptedSecretsRoundTripAndUseRandomNonces() {
        var crypto = new MfaCryptoService("ABEiM0RVZneImaq7zN3u_wARIjNEVWZ3iJmqu8zd7v8");
        String first = crypto.encrypt("TOPSECRET");
        String second = crypto.encrypt("TOPSECRET");
        assertNotEquals(first, second);
        assertEquals("TOPSECRET", crypto.decrypt(first));
        assertEquals("TOPSECRET", crypto.decrypt(second));
    }
}
