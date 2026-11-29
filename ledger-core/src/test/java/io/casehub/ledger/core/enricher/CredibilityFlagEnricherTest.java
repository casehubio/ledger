package io.casehub.ledger.core.enricher;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.model.LedgerAttestation;
import io.casehub.ledger.api.model.LedgerEntry;
import io.casehub.ledger.api.spi.AttestorCredibilityPolicy;
import io.casehub.ledger.api.spi.AttestorCredibilityPolicy.CredibilityAssessment;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CredibilityFlagEnricherTest {

    private static class TestEntry extends LedgerEntry {}

    @Test
    void enrich_withFlags_setsCredibilityFlags() {
        AttestorCredibilityPolicy policy = id ->
                new CredibilityAssessment(0.5, "suspect", Set.of(CredibilityFlag.COLLUSION_SUSPECT));

        var enricher = new CredibilityFlagEnricher(policy);
        var att = new LedgerAttestation();
        att.attestorId = "agent-a";

        enricher.enrich(att, new TestEntry());
        assertEquals("COLLUSION_SUSPECT", att.credibilityFlags);
    }

    @Test
    void enrich_neutral_leavesNull() {
        AttestorCredibilityPolicy policy = id -> CredibilityAssessment.NEUTRAL;

        var enricher = new CredibilityFlagEnricher(policy);
        var att = new LedgerAttestation();
        att.attestorId = "agent-a";

        enricher.enrich(att, new TestEntry());
        assertNull(att.credibilityFlags);
    }

    @Test
    void enrich_multipleFlags_sortedAlphabetically() {
        AttestorCredibilityPolicy policy = id ->
                new CredibilityAssessment(0.3, "multiple issues",
                        Set.of(CredibilityFlag.SUPPRESSED, CredibilityFlag.COLLUSION_SUSPECT));

        var enricher = new CredibilityFlagEnricher(policy);
        var att = new LedgerAttestation();
        att.attestorId = "agent-a";

        enricher.enrich(att, new TestEntry());
        assertEquals("COLLUSION_SUSPECT,SUPPRESSED", att.credibilityFlags);
    }

    @Test
    void enrich_emptyFlags_leavesNull() {
        AttestorCredibilityPolicy policy = id ->
                new CredibilityAssessment(1.0, null, Set.of());

        var enricher = new CredibilityFlagEnricher(policy);
        var att = new LedgerAttestation();
        att.attestorId = "agent-a";

        enricher.enrich(att, new TestEntry());
        assertNull(att.credibilityFlags);
    }

    @Test
    void name_returnsCredibilityFlag() {
        var enricher = new CredibilityFlagEnricher(id -> CredibilityAssessment.NEUTRAL);
        assertEquals("credibility-flag", enricher.name());
    }

    @Test
    void priority_returns60() {
        var enricher = new CredibilityFlagEnricher(id -> CredibilityAssessment.NEUTRAL);
        assertEquals(60, enricher.priority());
    }
}
