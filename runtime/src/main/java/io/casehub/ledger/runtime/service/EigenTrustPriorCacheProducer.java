package io.casehub.ledger.runtime.service;

import io.casehub.ledger.api.spi.ActorTrustScoreRepository;
import io.casehub.ledger.api.spi.CrossTenantLedgerEntryRepository;
import io.casehub.ledger.api.spi.TrustComputationCallback;
import io.casehub.ledger.api.spi.TrustScoreSnapshotRepository;
import io.casehub.ledger.core.federation.TrustBootstrapServiceCore;
import io.casehub.ledger.core.federation.TrustBootstrapSource;
import io.casehub.ledger.core.federation.TrustImportService;
import io.casehub.ledger.core.trust.DecayFunction;
import io.casehub.ledger.core.trust.EigenTrustComputer;
import io.casehub.ledger.core.trust.EigenTrustPriorCache;
import io.casehub.ledger.core.trust.PerActorTrustComputerCore;
import io.casehub.ledger.core.trust.RelevanceComposer;
import io.casehub.ledger.core.trust.TrustScoreCalculator;
import io.casehub.ledger.core.trust.TrustScoreComputationService;
import io.casehub.ledger.core.trust.TrustScorePublisherCore;
import io.casehub.ledger.runtime.config.LedgerConfig;
import io.casehub.ledger.runtime.config.LedgerConfigAdapter;
import io.casehub.ledger.runtime.qualifier.CrossTenant;
import io.casehub.ledger.runtime.service.routing.TrustScoreRoutingPublisher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class EigenTrustPriorCacheProducer {

    @Produces
    @ApplicationScoped
    EigenTrustPriorCache createCache(ActorTrustScoreRepository trustRepo) {
        return new EigenTrustPriorCache(trustRepo);
    }

    @Produces
    @ApplicationScoped
    TrustScoreComputationService createCoreService(
            @CrossTenant CrossTenantLedgerEntryRepository ledgerRepo,
            ActorTrustScoreRepository trustRepo,
            TrustScoreSnapshotRepository snapshotRepo,
            TrustScoreCalculator calculator,
            TrustScoreRoutingPublisher routingPublisher,
            LedgerConfig config,
            TrustBootstrapSource bootstrapSource,
            TrustImportService importService,
            DecayFunction decayFunction,
            RelevanceComposer relevanceComposer,
            @Any Instance<TrustComputationCallback> callbacks) {

        var properties = LedgerConfigAdapter.mapTrustScore(config.trustScore());
        var perActor = new PerActorTrustComputerCore(calculator, trustRepo, snapshotRepo);
        var publisherCore = new TrustScorePublisherCore(routingPublisher, properties);
        var bootstrapCore = new TrustBootstrapServiceCore(bootstrapSource, importService);
        var eigenTrust = new EigenTrustComputer(config.trustScore().eigentrust().alpha());

        return new TrustScoreComputationService(
                ledgerRepo, trustRepo, snapshotRepo, perActor, publisherCore,
                properties, bootstrapCore, eigenTrust, decayFunction, relevanceComposer,
                callbacks.stream().toList());
    }
}
