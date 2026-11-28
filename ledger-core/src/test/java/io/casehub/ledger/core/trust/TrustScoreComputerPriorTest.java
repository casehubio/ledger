package io.casehub.ledger.core.trust;

import io.casehub.ledger.api.model.AttestationVerdict;
import io.casehub.ledger.api.model.LedgerAttestation;
import io.casehub.ledger.api.model.LedgerEntry;
import io.casehub.ledger.api.model.LedgerEntryType;
import io.casehub.platform.api.identity.ActorType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class TrustScoreComputerPriorTest {

    private static final Instant NOW = Instant.parse("2026-06-15T12:00:00Z");

    private final TrustScoreComputer computer = new TrustScoreComputer(90);

    private static LedgerEntry decision(String actorId) {
        LedgerEntry e = new LedgerEntry() {};
        e.id = UUID.randomUUID();
        e.subjectId = UUID.randomUUID();
        e.sequenceNumber = 1;
        e.entryType = LedgerEntryType.EVENT;
        e.actorId = actorId;
        e.actorType = ActorType.AGENT;
        e.occurredAt = NOW;
        return e;
    }

    private static LedgerAttestation attestation(UUID entryId, String attestorId,
                                                  AttestationVerdict verdict) {
        LedgerAttestation att = new LedgerAttestation();
        att.id = UUID.randomUUID();
        att.ledgerEntryId = entryId;
        att.subjectId = UUID.randomUUID();
        att.attestorId = attestorId;
        att.attestorType = ActorType.AGENT;
        att.verdict = verdict;
        att.confidence = 1.0;
        att.occurredAt = NOW;
        return att;
    }

    @Test
    void uninformedPrior_sameAsDefault() {
        LedgerEntry d = decision("alice");
        LedgerAttestation a = attestation(d.id, "bob", AttestationVerdict.SOUND);

        TrustScoreComputer.ActorScore withDefault = computer.compute(
                List.of(d), Map.of(d.id, List.of(a)), NOW);
        TrustScoreComputer.ActorScore withUninformed = computer.compute(
                List.of(d), Map.of(d.id, List.of(a)), NOW,
                AttestationWeights.NEUTRAL, BetaPrior.UNINFORMED);

        assertThat(withUninformed.trustScore()).isCloseTo(withDefault.trustScore(), within(1e-9));
        assertThat(withUninformed.alpha()).isCloseTo(withDefault.alpha(), within(1e-9));
        assertThat(withUninformed.beta()).isCloseTo(withDefault.beta(), within(1e-9));
    }

    @Test
    void positivePrior_shiftsScoreUpward_noAttestations() {
        LedgerEntry d = decision("alice");
        BetaPrior positivePrior = new BetaPrior(3.0, 1.0);

        TrustScoreComputer.ActorScore score = computer.compute(
                List.of(d), Map.of(), NOW,
                AttestationWeights.NEUTRAL, positivePrior);

        assertThat(score.trustScore()).isCloseTo(0.75, within(0.001));
        assertThat(score.alpha()).isCloseTo(3.0, within(1e-9));
        assertThat(score.beta()).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void priorWashesOut_withManyAttestations() {
        LedgerEntry d = decision("alice");
        java.util.List<LedgerAttestation> attestations = new java.util.ArrayList<>();
        for (int i = 0; i < 50; i++) {
            attestations.add(attestation(d.id, "reviewer-" + i, AttestationVerdict.SOUND));
        }

        BetaPrior negativePrior = new BetaPrior(1.0, 5.0);

        TrustScoreComputer.ActorScore withNegPrior = computer.compute(
                List.of(d), Map.of(d.id, attestations), NOW,
                AttestationWeights.NEUTRAL, negativePrior);
        TrustScoreComputer.ActorScore withUninformed = computer.compute(
                List.of(d), Map.of(d.id, attestations), NOW,
                AttestationWeights.NEUTRAL, BetaPrior.UNINFORMED);

        assertThat(withNegPrior.trustScore())
                .isCloseTo(withUninformed.trustScore(), within(0.08));
    }
}
