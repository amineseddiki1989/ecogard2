package com.ecoguard.tracking.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Service responsable de la génération et de la gestion des signatures acoustiques uniques.
 * Chaque signature est composée d'une paire de fréquences (mark et space) dans la plage FSK EcoGuard.
 */
@Service
@Slf4j
public class AcousticSignatureService {

    // Constantes pour la génération des signatures acoustiques
    private static final int MIN_FREQUENCY = 18000; // Hz - Fréquence minimale dans la plage ultrasonique
    private static final int MAX_FREQUENCY = 22000; // Hz - Fréquence maximale dans la plage ultrasonique
    private static final int MIN_BANDWIDTH = 200;   // Hz - Écart minimal entre mark et space
    private static final int MAX_BANDWIDTH = 800;   // Hz - Écart maximal entre mark et space
    private static final int FREQUENCY_STEP = 50;   // Hz - Pas de fréquence pour éviter les collisions
    
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Génère une signature acoustique unique composée d'une paire de fréquences mark et space.
     * 
     * @return Une chaîne représentant la signature acoustique au format "markFreq:spaceFreq:bandwidth"
     */
    public String generateUniqueAcousticSignature() {
        int attempts = 0;
        int maxAttempts = 100;
        
        while (attempts < maxAttempts) {
            try {
                // Générer une fréquence centrale dans la plage autorisée
                int centerFreq = generateCenterFrequency();
                
                // Générer une largeur de bande aléatoire
                int bandwidth = MIN_BANDWIDTH + secureRandom.nextInt(MAX_BANDWIDTH - MIN_BANDWIDTH + 1);
                
                // Calculer les fréquences mark et space
                int markFreq = centerFreq + (bandwidth / 2);
                int spaceFreq = centerFreq - (bandwidth / 2);
                
                // Vérifier que les fréquences sont dans la plage autorisée
                if (isValidFrequencyPair(markFreq, spaceFreq)) {
                    // Arrondir aux pas de fréquence pour éviter les collisions
                    markFreq = roundToFrequencyStep(markFreq);
                    spaceFreq = roundToFrequencyStep(spaceFreq);
                    
                    String signature = formatSignature(markFreq, spaceFreq, bandwidth);
                    
                    log.debug("Generated acoustic signature: {} (attempt {})", signature, attempts + 1);
                    return signature;
                }
                
                attempts++;
                
            } catch (Exception e) {
                log.warn("Error generating acoustic signature on attempt {}: {}", attempts + 1, e.getMessage());
                attempts++;
            }
        }
        
        // Fallback: générer une signature basique si toutes les tentatives échouent
        log.warn("Failed to generate optimal signature after {} attempts, using fallback", maxAttempts);
        return generateFallbackSignature();
    }

    /**
     * Parse une signature acoustique pour extraire les fréquences mark et space.
     * 
     * @param signature La signature acoustique au format "markFreq:spaceFreq:bandwidth"
     * @return Un objet AcousticSignatureInfo contenant les détails de la signature
     */
    public AcousticSignatureInfo parseSignature(String signature) {
        try {
            String[] parts = signature.split(":");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Invalid signature format. Expected 'markFreq:spaceFreq:bandwidth'");
            }
            
            int markFreq = Integer.parseInt(parts[0]);
            int spaceFreq = Integer.parseInt(parts[1]);
            int bandwidth = Integer.parseInt(parts[2]);
            
            return new AcousticSignatureInfo(markFreq, spaceFreq, bandwidth);
            
        } catch (Exception e) {
            log.error("Error parsing acoustic signature '{}': {}", signature, e.getMessage());
            throw new IllegalArgumentException("Invalid acoustic signature format", e);
        }
    }

    /**
     * Valide qu'une signature acoustique est dans les paramètres acceptables.
     * 
     * @param signature La signature à valider
     * @return true si la signature est valide, false sinon
     */
    public boolean isValidSignature(String signature) {
        try {
            AcousticSignatureInfo info = parseSignature(signature);
            return isValidFrequencyPair(info.getMarkFreq(), info.getSpaceFreq()) &&
                   info.getBandwidth() >= MIN_BANDWIDTH &&
                   info.getBandwidth() <= MAX_BANDWIDTH;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Génère une signature de recherche optimisée pour la détection d'un appareil volé.
     * Cette signature peut inclure des paramètres de tolérance pour améliorer la détection.
     * 
     * @param originalSignature La signature originale de l'appareil volé
     * @return Une signature de recherche avec paramètres de tolérance
     */
    public String generateSearchSignature(String originalSignature) {
        try {
            AcousticSignatureInfo info = parseSignature(originalSignature);
            
            // Ajouter une tolérance de ±25 Hz pour compenser les variations environnementales
            int tolerance = 25;
            
            return String.format("%d:%d:%d:tolerance:%d", 
                info.getMarkFreq(), 
                info.getSpaceFreq(), 
                info.getBandwidth(),
                tolerance);
                
        } catch (Exception e) {
            log.error("Error generating search signature from '{}': {}", originalSignature, e.getMessage());
            return originalSignature; // Retourner la signature originale en cas d'erreur
        }
    }

    private int generateCenterFrequency() {
        // Générer une fréquence centrale en évitant les bords de la plage
        int minCenter = MIN_FREQUENCY + (MAX_BANDWIDTH / 2);
        int maxCenter = MAX_FREQUENCY - (MAX_BANDWIDTH / 2);
        
        return minCenter + secureRandom.nextInt(maxCenter - minCenter + 1);
    }

    private boolean isValidFrequencyPair(int markFreq, int spaceFreq) {
        return markFreq >= MIN_FREQUENCY && 
               markFreq <= MAX_FREQUENCY &&
               spaceFreq >= MIN_FREQUENCY && 
               spaceFreq <= MAX_FREQUENCY &&
               Math.abs(markFreq - spaceFreq) >= MIN_BANDWIDTH;
    }

    private int roundToFrequencyStep(int frequency) {
        return Math.round((float) frequency / FREQUENCY_STEP) * FREQUENCY_STEP;
    }

    private String formatSignature(int markFreq, int spaceFreq, int bandwidth) {
        return String.format("%d:%d:%d", markFreq, spaceFreq, bandwidth);
    }

    private String generateFallbackSignature() {
        // Signature de base garantie de fonctionner
        int markFreq = 19000;
        int spaceFreq = 18500;
        int bandwidth = 500;
        
        // Ajouter un élément aléatoire pour éviter les collisions
        int randomOffset = secureRandom.nextInt(10) * FREQUENCY_STEP;
        markFreq += randomOffset;
        spaceFreq += randomOffset;
        
        return formatSignature(markFreq, spaceFreq, bandwidth);
    }

    /**
     * Classe interne pour représenter les informations d'une signature acoustique.
     */
    public static class AcousticSignatureInfo {
        private final int markFreq;
        private final int spaceFreq;
        private final int bandwidth;

        public AcousticSignatureInfo(int markFreq, int spaceFreq, int bandwidth) {
            this.markFreq = markFreq;
            this.spaceFreq = spaceFreq;
            this.bandwidth = bandwidth;
        }

        public int getMarkFreq() { return markFreq; }
        public int getSpaceFreq() { return spaceFreq; }
        public int getBandwidth() { return bandwidth; }
        public int getCenterFreq() { return (markFreq + spaceFreq) / 2; }

        @Override
        public String toString() {
            return String.format("AcousticSignature{mark=%dHz, space=%dHz, bandwidth=%dHz, center=%dHz}", 
                markFreq, spaceFreq, bandwidth, getCenterFreq());
        }
    }
}

