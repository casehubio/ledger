package io.casehub.ledger.runtime.service;

import io.casehub.ledger.api.model.LedgerAttestation;
import io.casehub.ledger.api.model.LedgerEntry;
import io.casehub.ledger.api.spi.AttestorCredibilityPolicy;
import io.casehub.ledger.api.spi.LedgerAttestationEnricher;
import io.casehub.ledger.core.enricher.CredibilityFlagEnricher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class CredibilityFlagAttestationEnricher implements LedgerAttestationEnricher {

    private final CredibilityFlagEnricher core;

    @Inject
    public CredibilityFlagAttestationEnricher(AttestorCredibilityPolicy credibilityPolicy) {
        this.core = new CredibilityFlagEnricher(credibilityPolicy);
    }

    @Override
    public void enrich(LedgerAttestation attestation, LedgerEntry entry) {
        core.enrich(attestation, entry);
    }

    @Override
    public int priority() {
        return core.priority();
    }

    @Override
    public String name() {
        return core.name();
    }
}
