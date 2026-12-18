package com.tdb.vazhipadu.common;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Normalises Indian mobile numbers to their 10-digit form so that "+91 98470-12345" and
 * "9847012345" are stored, and later searched, as the same value.
 */
public final class PhoneNumbers {

    private static final Pattern SEPARATORS = Pattern.compile("[\\s-]");
    private static final Pattern INDIAN_MOBILE = Pattern.compile("(?:\\+91|91|0)?([6-9]\\d{9})");

    private PhoneNumbers() {
    }

    public static Optional<String> normalize(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        var matcher = INDIAN_MOBILE.matcher(SEPARATORS.matcher(raw.trim()).replaceAll(""));
        return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
    }
}
