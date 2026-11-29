package io.casehub.ledger.core.repository;

import io.casehub.ledger.api.model.CredibilityFlag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CredibilityFlagParserTest {

    @Test
    void parseAndCount_validFlags_countsCorrectly() {
        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        CredibilityFlagParser.parseAndCount("COLLUSION_SUSPECT,SUPPRESSED", counts);
        assertEquals(Map.of(CredibilityFlag.COLLUSION_SUSPECT, 1L, CredibilityFlag.SUPPRESSED, 1L), counts);
    }

    @Test
    void parseAndCount_nullInput_noOp() {
        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        CredibilityFlagParser.parseAndCount(null, counts);
        assertTrue(counts.isEmpty());
    }

    @Test
    void parseAndCount_emptyInput_noOp() {
        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        CredibilityFlagParser.parseAndCount("", counts);
        assertTrue(counts.isEmpty());
    }

    @Test
    void parseAndCount_unrecognisedFlag_skippedWithoutException() {
        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        CredibilityFlagParser.parseAndCount("COLLUSION_SUSPECT,REMOVED_FLAG,SUPPRESSED", counts);
        assertEquals(Map.of(CredibilityFlag.COLLUSION_SUSPECT, 1L, CredibilityFlag.SUPPRESSED, 1L), counts);
    }

    @Test
    void parseAndCount_accumulates() {
        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        CredibilityFlagParser.parseAndCount("COLLUSION_SUSPECT", counts);
        CredibilityFlagParser.parseAndCount("COLLUSION_SUSPECT", counts);
        assertEquals(Map.of(CredibilityFlag.COLLUSION_SUSPECT, 2L), counts);
    }
}
