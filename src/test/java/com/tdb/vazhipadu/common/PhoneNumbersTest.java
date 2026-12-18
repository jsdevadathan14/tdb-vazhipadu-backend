package com.tdb.vazhipadu.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumbersTest {

    @ParameterizedTest
    @ValueSource(strings = {"9847012345", "+919847012345", "+91 98470 12345", "91-98470-12345", "09847012345"})
    void normalisesIndianMobileFormatsToTenDigits(String raw) {
        assertThat(PhoneNumbers.normalize(raw)).contains("9847012345");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"12345", "5847012345", "98470123456", "98470abcde", "+1 9847012345"})
    void rejectsAnythingThatIsNotAnIndianMobileNumber(String raw) {
        assertThat(PhoneNumbers.normalize(raw)).isEmpty();
    }
}
