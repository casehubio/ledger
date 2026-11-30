package io.casehub.ledger.api.spi;

import io.casehub.ledger.api.model.LedgerAttestation;
import io.casehub.ledger.api.model.LedgerEntry;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Post-computation hook invoked by the trust score computation pipeline after
 * each actor's trust scores have been computed.
 *
 * <p>Lets cross-module integrations (for example evidence diversity assessment)
 * participate in the trust computation pipeline without the ledger depending
 * on them.
 *
 * <p>Discovered via {@code Instance<TrustComputationCallback>} (Quarkus) or
 * {@code ObjectProvider<TrustComputationCallback>} (Spring).
 *
 * <p>Failures are non-fatal: an exception thrown by a callback is logged and
 * the computation continues with the remaining callbacks and actors.
 */
public interface TrustComputationCallback {

    /**
     * Called after trust scores for {@code actorId} have been computed.
     *
     * @param actorId             the actor whose scores were computed
     * @param decisions           the actor's ledger events used in the computation
     * @param attestationsByEntry attestations for the actor's entries, keyed by entry id
     */
    void afterActorComputation(String actorId,
                               List<LedgerEntry> decisions,
                               Map<UUID, List<LedgerAttestation>> attestationsByEntry);
}
