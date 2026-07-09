package com.thosem.abiijava.constant;

import java.util.Set;

public final class LanguageCode {

    public static final String ENGLISH = "en";
    public static final String FRENCH = "fr";
    public static final String DEFAULT = ENGLISH;

    private static final Set<String> SUPPORTED_CODES = Set.of(ENGLISH, FRENCH);

    private LanguageCode() {
    }

    public static boolean isSupported(String languageCode) {
        return SUPPORTED_CODES.contains(languageCode);
    }
}
