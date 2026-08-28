package com.tripapp.backend.chat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for LeetSpeakTranslator.
 * Verifies that leet-speak characters are correctly normalized to plain letters.
 */
class LeetSpeakTranslatorTest {

    // ------------------------------------------------------------------ //
    //  TEST 1 – Standard leet characters are replaced with letters
    // ------------------------------------------------------------------ //
    @Test
    void normalize_LeetCharacters_ShouldReturnPlainLetters() {
        // Arrange
        String input = "H3ll0 W0rld";     // 3 → e,  0 → o

        // Act
        String result = LeetSpeakTranslator.normalize(input);

        // Assert
        assertEquals("hello world", result);
    }

    // ------------------------------------------------------------------ //
    //  TEST 2 – Plain text is returned as lowercase without modification
    // ------------------------------------------------------------------ //
    @Test
    void normalize_PlainText_ShouldReturnLowercase() {
        // Arrange
        String input = "Hello World";

        // Act
        String result = LeetSpeakTranslator.normalize(input);

        // Assert
        assertEquals("hello world", result);
    }

    // ------------------------------------------------------------------ //
    //  TEST 3 – Null input returns empty string instead of throwing
    // ------------------------------------------------------------------ //
    @Test
    void normalize_NullInput_ShouldReturnEmptyString() {
        // Act
        String result = LeetSpeakTranslator.normalize(null);

        // Assert
        assertEquals("", result);
    }
}

