package com.thosem.abiijava.service.security;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.security.MfaCredential;
import com.thosem.abiijava.entity.security.MfaRecoveryCode;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.repository.security.MfaCredentialRepository;
import com.thosem.abiijava.repository.security.MfaRecoveryCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

@Service
public class MfaService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private final MfaCredentialRepository credentials;
    private final MfaRecoveryCodeRepository recoveryCodes;
    private final MfaCryptoService crypto;
    private final TotpService totp;
    private final PasswordEncoder passwordEncoder;
    private final SecurityAuditService audit;
    private final String issuer;

    public MfaService(MfaCredentialRepository credentials,
                      MfaRecoveryCodeRepository recoveryCodes,
                      MfaCryptoService crypto,
                      TotpService totp,
                      PasswordEncoder passwordEncoder,
                      SecurityAuditService audit,
                      @Value("${app.security.mfa.issuer:ABII}") String issuer) {
        this.credentials = credentials;
        this.recoveryCodes = recoveryCodes;
        this.crypto = crypto;
        this.totp = totp;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
        this.issuer = issuer;
    }

    public String newSecret() { return totp.generateSecret(); }

    public String provisioningUri(User user, String secret) {
        String label = encode(issuer + ":" + user.getEmail());
        return "otpauth://totp/" + label + "?secret=" + encode(secret)
                + "&issuer=" + encode(issuer) + "&algorithm=SHA1&digits=6&period=30";
    }

    @Transactional
    public List<String> enable(User user, String secret, String code) {
        var verification = totp.verify(secret, normalizeTotp(code), Instant.now(), null);
        if (!verification.valid()) {
            audit.failure("MFA_ENROLLMENT", user.getPublicId(), "Invalid confirmation code");
            throw new BadRequestException("That authenticator code is invalid. Check the device time and try again.");
        }
        MfaCredential credential = credentials.findWithLockByUser(user)
                .orElseGet(() -> new MfaCredential(user, crypto.encrypt(secret)));
        if (credential.isEnabled()) throw new BadRequestException("Two-factor authentication is already enabled.");
        credential.rotateSecret(crypto.encrypt(secret));
        credential.enable(LocalDateTime.now());
        credential.recordTimeStep(verification.timeStep());
        credentials.save(credential);
        List<String> codes = replaceRecoveryCodes(credential);
        audit.success("MFA_ENABLED", user.getPublicId(), "Authenticator app enrolled");
        return codes;
    }

    @Transactional
    public VerifyResult verify(User user, String suppliedCode) {
        MfaCredential credential = credentials.findWithLockByUser(user)
                .filter(MfaCredential::isEnabled)
                .orElseThrow(() -> new BadRequestException("Two-factor authentication is not enabled."));
        String normalized = suppliedCode == null ? "" : suppliedCode.trim();
        if (normalized.matches("\\d{6}")) {
            var result = totp.verify(crypto.decrypt(credential.getEncryptedSecret()),
                    normalized, Instant.now(), credential.getLastUsedTimeStep());
            if (result.replayed()) return VerifyResult.REPLAYED;
            if (!result.valid()) return VerifyResult.INVALID;
            credential.recordTimeStep(result.timeStep());
            return VerifyResult.TOTP;
        }
        String hash = hashRecoveryCode(normalized);
        var recovery = recoveryCodes.findByCredentialAndCodeHashAndUsedAtIsNull(credential, hash);
        if (recovery.isEmpty()) return VerifyResult.INVALID;
        recovery.get().consume(LocalDateTime.now());
        return VerifyResult.RECOVERY_CODE;
    }

    @Transactional
    public List<String> regenerateRecoveryCodes(User user, String code) {
        VerifyResult result = verify(user, code);
        if (result == VerifyResult.INVALID || result == VerifyResult.REPLAYED) {
            throw new BadRequestException("Enter a valid authenticator or recovery code.");
        }
        MfaCredential credential = credentials.findByUser(user).orElseThrow();
        List<String> generated = replaceRecoveryCodes(credential);
        audit.success("MFA_RECOVERY_CODES_REGENERATED", user.getPublicId(), null);
        return generated;
    }

    @Transactional
    public void disable(User user, String password, String code) {
        if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            audit.failure("MFA_DISABLED", user.getPublicId(), "Current password rejected");
            throw new BadRequestException("Current password is incorrect.");
        }
        VerifyResult result = verify(user, code);
        if (result == VerifyResult.INVALID || result == VerifyResult.REPLAYED) {
            audit.failure("MFA_DISABLED", user.getPublicId(), "Second factor rejected");
            throw new BadRequestException("Enter a valid authenticator or recovery code.");
        }
        MfaCredential credential = credentials.findWithLockByUser(user).orElseThrow();
        recoveryCodes.deleteByCredential(credential);
        credential.disable();
        audit.success("MFA_DISABLED", user.getPublicId(), null);
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(User user) {
        return credentials.existsByUserAndEnabledTrue(user);
    }

    @Transactional(readOnly = true)
    public long remainingRecoveryCodes(User user) {
        return credentials.findByUser(user)
                .map(recoveryCodes::countByCredentialAndUsedAtIsNull).orElse(0L);
    }

    public boolean isMandatory(User user) {
        return user.getRoles().stream()
                .anyMatch(role -> "ROOT".equals(role.getName()) || "ADMIN".equals(role.getName()));
    }

    private List<String> replaceRecoveryCodes(MfaCredential credential) {
        recoveryCodes.deleteByCredential(credential);
        List<String> raw = new ArrayList<>();
        for (int index = 0; index < 10; index++) {
            String code = randomRecoveryCode();
            raw.add(code);
            recoveryCodes.save(new MfaRecoveryCode(credential, hashRecoveryCode(code)));
        }
        return raw;
    }

    private String randomRecoveryCode() {
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            if (i > 0 && i % 4 == 0) value.append('-');
            value.append(RECOVERY_ALPHABET[RANDOM.nextInt(RECOVERY_ALPHABET.length)]);
        }
        return value.toString();
    }

    private String hashRecoveryCode(String code) {
        try {
            String normalized = code.replace("-", "").replace(" ", "")
                    .toUpperCase(java.util.Locale.ROOT);
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String normalizeTotp(String value) {
        return value == null ? "" : value.replace(" ", "");
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    public enum VerifyResult { TOTP, RECOVERY_CODE, INVALID, REPLAYED }
}
