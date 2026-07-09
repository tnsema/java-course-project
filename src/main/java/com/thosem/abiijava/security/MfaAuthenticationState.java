package com.thosem.abiijava.security;

public final class MfaAuthenticationState {
    public static final String PENDING_EMAIL = "ABII_MFA_PENDING_EMAIL";
    public static final String PENDING_EXPIRES = "ABII_MFA_PENDING_EXPIRES";
    public static final String PENDING_TARGET = "ABII_MFA_PENDING_TARGET";
    public static final String PENDING_ATTEMPTS = "ABII_MFA_PENDING_ATTEMPTS";
    public static final String VERIFIED = "ABII_MFA_VERIFIED";
    public static final String ENROLLMENT_SECRET = "ABII_MFA_ENROLLMENT_SECRET";
    public static final String ENROLLMENT_STARTED = "ABII_MFA_ENROLLMENT_STARTED";

    private MfaAuthenticationState() {}
}
