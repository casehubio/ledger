package io.casehub.ledger.core.enricher;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.model.LedgerAttestation;
import io.casehub.ledger.api.model.LedgerEntry;
import io.casehub.ledger.api.spi.AttestorCredibilityPolicy;
import io.casehub.ledger.api.spi.AttestorCredibilityPolicy.CredibilityAssessment;
import io.casehub.ledger.api.spi.LedgerAttestationEnricher;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Persists {@link CredibilityFlag} values on attestations at write time.
 * Calls {@link AttestorCredibilityPolicy#assess(String)} and stores non-empty
 * flag sets as a comma-separated string in {@code credibilityFlags}.
 */
public class CredibilityFlagEnricher implements LedgerAttestationEnricher {

    private final AttestorCredibilityPolicy credibilityPolicy;

    public CredibilityFlagEnricher(AttestorCredibilityPolicy credibilityPolicy) {
        this.credibilityPolicy = credibilityPolicy;
    }

    @Override
    public void enrich(LedgerAttestation attestation, LedgerEntry entry) {
        CredibilityAssessment assessment = credibilityPolicy.assess(attestation.attestorId);
        Set<CredibilityFlag> flags = assessment.flags();
        if (flags != null && !flags.isEmpty()) {
            attestation.credibilityFlags = flags.stream()
                    .map(Enum::name)
                    .sorted()
                    .collect(Collectors.joining(","));
        }
    }

    @Override
    public int priority() {
        return 60;
    }

    @Override
    public String name() {
        return "credibility-flag";
    }
}
