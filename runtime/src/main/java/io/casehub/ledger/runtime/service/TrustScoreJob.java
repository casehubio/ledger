package io.casehub.ledger.runtime.service;

import io.casehub.ledger.core.trust.EigenTrustPriorCache;
import io.casehub.ledger.core.trust.TrustScoreComputationService;
import io.casehub.ledger.runtime.config.LedgerConfig;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class TrustScoreJob {

    @Inject
    LedgerConfig config;

    @Inject
    TrustScoreComputationService coreService;

    @Inject
    EigenTrustPriorCache eigenTrustPriorCache;

    @Scheduled(every = "{casehub.ledger.trust-score.schedule:24h}", identity = "ledger-trust-score-job")
    @Transactional
    public void computeTrustScores() {
        if (!config.trustScore().enabled()
            || !config.trustScore().materialization().enabled()) {
            return;
        }
        runComputation();
    }

    @Transactional
    public void runComputation() {
        TrustScoreComputationService.ComputationResult result = coreService.runComputation();
        eigenTrustPriorCache.replaceAll(result.derivedPriors());
    }

}
