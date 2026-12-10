
package com.voapi2.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ThreatDetectionServiceTest {

    private final WekaThreatPredictionService wekaService =
            new WekaThreatPredictionService();

    private final ThreatDetectionService service =
            new ThreatDetectionService(wekaService);

    @Test
    void sameUserShouldReturnNormal() {
        assertEquals(
                "NORMAL",
                service.analyzeBolaRisk(1L, 1L)
        );
    }

    @Test
    void differentUserShouldFlagPotentialBola() {
        assertEquals(
                "POTENTIAL_BOLA",
                service.analyzeBolaRisk(1L, 2L)
        );
    }

    @Test
    void missingIdentityShouldReturnUnknown() {
        assertEquals(
                "UNKNOWN",
                service.analyzeBolaRisk(null, 2L)
        );
    }

    @Test
    void bolaRiskScoreShouldBeTen() {
        assertEquals(
                10,
                service.calculateRiskScore("BOLA")
        );
    }
}
