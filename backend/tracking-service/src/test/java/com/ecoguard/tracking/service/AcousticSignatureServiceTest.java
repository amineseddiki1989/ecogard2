package com.ecoguard.tracking.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class AcousticSignatureServiceTest {

    private AcousticSignatureService acousticSignatureService;

    @BeforeEach
    void setUp() {
        acousticSignatureService = new AcousticSignatureService();
    }

    @Test
    @DisplayName("Should generate a unique acoustic signature in the correct format")
    void generateUniqueAcousticSignature_shouldGenerateValidSignature() {
        String signature = acousticSignatureService.generateUniqueAcousticSignature();
        assertNotNull(signature);
        assertTrue(signature.matches("\\d+:\\d+:\\d+"));

        AcousticSignatureService.AcousticSignatureInfo info = acousticSignatureService.parseSignature(signature);
        assertTrue(info.getMarkFreq() >= 18000 && info.getMarkFreq() <= 22000);
        assertTrue(info.getSpaceFreq() >= 18000 && info.getSpaceFreq() <= 22000);
        assertTrue(Math.abs(info.getMarkFreq() - info.getSpaceFreq()) >= 200);
    }

    @Test
    @DisplayName("Should generate multiple unique acoustic signatures")
    void generateUniqueAcousticSignature_shouldGenerateUniqueSignatures() {
        Set<String> signatures = new HashSet<>();
        int numSignatures = 100;
        for (int i = 0; i < numSignatures; i++) {
            String signature = acousticSignatureService.generateUniqueAcousticSignature();
            assertTrue(signatures.add(signature), "Signature should be unique: " + signature);
        }
    }

    @Test
    @DisplayName("Should parse a valid acoustic signature")
    void parseSignature_shouldParseValidSignature() {
        String signature = "19000:18500:500";
        AcousticSignatureService.AcousticSignatureInfo info = acousticSignatureService.parseSignature(signature);
        assertNotNull(info);
        assertEquals(19000, info.getMarkFreq());
        assertEquals(18500, info.getSpaceFreq());
        assertEquals(500, info.getBandwidth());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException for invalid signature format")
    void parseSignature_shouldThrowForInvalidFormat() {
        assertThrows(IllegalArgumentException.class, () -> acousticSignatureService.parseSignature("19000:18500"));
        assertThrows(IllegalArgumentException.class, () -> acousticSignatureService.parseSignature("invalid"));
    }

    @Test
    @DisplayName("Should validate a correct acoustic signature")
    void isValidSignature_shouldReturnTrueForValidSignature() {
        String signature = acousticSignatureService.generateUniqueAcousticSignature();
        assertTrue(acousticSignatureService.isValidSignature(signature));
    }

    @Test
    @DisplayName("Should invalidate an incorrect acoustic signature")
    void isValidSignature_shouldReturnFalseForInvalidSignature() {
        assertFalse(acousticSignatureService.isValidSignature("100:200:300")); // Frequencies out of range
        assertFalse(acousticSignatureService.isValidSignature("19000:19050:50")); // Bandwidth too small
        assertFalse(acousticSignatureService.isValidSignature("invalid"));
    }

    @Test
    @DisplayName("Should generate a search signature with tolerance")
    void generateSearchSignature_shouldAddTolerance() {
        String originalSignature = "19000:18500:500";
        String searchSignature = acousticSignatureService.generateSearchSignature(originalSignature);
        assertNotNull(searchSignature);
        assertTrue(searchSignature.startsWith(originalSignature));
        assertTrue(searchSignature.contains(":tolerance:"));
        assertTrue(searchSignature.endsWith(":25")); // Default tolerance is 25
    }

    @Test
    @DisplayName("Should return original signature if parsing fails for search signature")
    void generateSearchSignature_shouldReturnOriginalOnParseError() {
        String invalidSignature = "invalid";
        assertEquals(invalidSignature, acousticSignatureService.generateSearchSignature(invalidSignature));
    }
}


