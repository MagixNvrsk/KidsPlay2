package com.magix.kidsplay;

import org.junit.Test;
import static org.junit.Assert.*;

public class PinInputValidatorTest {
    @Test public void acceptsMatchingFourAsciiDigits() {
        assertTrue(PinInputValidator.isValidPair("0427", "0427"));
    }

    @Test public void rejectsNullOrEmptyValues() {
        assertFalse(PinInputValidator.isValidPair(null, "1234"));
        assertFalse(PinInputValidator.isValidPair("1234", null));
        assertFalse(PinInputValidator.isValidPair("", ""));
    }

    @Test public void rejectsWrongLength() {
        assertFalse(PinInputValidator.isValidPair("123", "123"));
        assertFalse(PinInputValidator.isValidPair("12345", "12345"));
    }

    @Test public void rejectsMismatchedConfirmation() {
        assertFalse(PinInputValidator.isValidPair("1234", "1235"));
    }

    @Test public void rejectsNonAsciiDigitsAndLetters() {
        assertFalse(PinInputValidator.isValidPair("12a4", "12a4"));
        assertFalse(PinInputValidator.isValidPair("１２３４", "１２３４"));
    }
}
