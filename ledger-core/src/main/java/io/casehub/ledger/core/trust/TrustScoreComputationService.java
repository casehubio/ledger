package io.casehub.ledger.core.trust;

import io.casehub.ledger.api.model.ActorTrustScoreBase;
import io.casehub.ledger.api.model.LedgerAttestation;
import io.casehub.ledger.api.model.LedgerEntry;
import io.casehub.ledger.api.model.ScoreType;
import io.casehub.ledger.api.spi.ActorTrustScoreRepository;
import io.casehub.ledger.api.spi.CrossTenantLedgerEntryRepository;
import io.casehub.ledger.api.spi.TrustComputationCallback;
import io.casehub.ledger.api.spi.TrustScoreSnapshotRepository;
import io.casehub.ledger.core.config.TrustScoreProperties;
import io.casehub.ledger.core.federation.TrustBootstrapServiceCore;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class TrustScoreComputationService {

    private static final Logger LOG = Logger.getLogger(TrustScoreComputationService.class.getName());

    private final CrossTenantLedgerEntryRepository ledgerRepo;
    private final ActorTrustScoreRepository        trustRepo;
    private final TrustScoreSnapshotRepository     snapshotRepo;
    private final PerActorTrustComputerCore        perActorComputer;
    private final TrustScorePublisherCore          publisher;
    private final TrustScoreProperties             properties;
    private final TrustBootstrapServiceCore        bootstrapService;
    private final EigenTrustComputer               eigenTrustComputer;
    private final DecayFunction                    decayFunction;
    private final RelevanceComposer                relevanceComposer;
    private final List<TrustComputationCallback>   callbacks;

    public TrustScoreComputationService(CrossTenantLedgerEntryRepository ledgerRepo,
                                        ActorTrustScoreRepository trustRepo,
                                        TrustScoreSnapshotRepository snapshotRepo,
                                        PerActorTrustComputerCore perActorComputer,
                                        TrustScorePublisherCore publisher,
                                        TrustScoreProperties properties,
                                        TrustBootstrapServiceCore bootstrapService,
                                        EigenTrustComputer eigenTrustComputer,
                                        DecayFunction decayFunction,
                                        RelevanceComposer relevanceComposer) {
        this(ledgerRepo, trustRepo, snapshotRepo, perActorComputer, publisher, properties,
             bootstrapService, eigenTrustComputer, decayFunction, relevanceComposer, List.of());
    }

    public TrustScoreComputationService(CrossTenantLedgerEntryRepository ledgerRepo,
                                        ActorTrustScoreRepository trustRepo,
                                        TrustScoreSnapshotRepository snapshotRepo,
                                        PerActorTrustComputerCore perActorComputer,
                                        TrustScorePublisherCore publisher,
                                        TrustScoreProperties properties,
                                        TrustBootstrapServiceCore bootstrapService,
                                        EigenTrustComputer eigenTrustComputer,
                                        DecayFunction decayFunction,
                                        RelevanceComposer relevanceComposer,
                                        List<TrustComputationCallback> callbacks) {
        this.ledgerRepo         = ledgerRepo;
        this.trustRepo          = trustRepo;
        this.snapshotRepo       = snapshotRepo;
        this.perActorComputer   = perActorComputer;
        this.publisher          = publisher;
        this.properties         = properties;
        this.bootstrapService   = bootstrapService;
        this.eigenTrustComputer = eigenTrustComputer;
        this.decayFunction      = decayFunction;
        this.relevanceComposer  = relevanceComposer;
        this.callbacks          = List.copyOf(callbacks);
    }


    public record ComputationResult(Map<String, BetaPrior> derivedPriors) {}

    public ComputationResult runComputation() {
        Map<String, ActorTrustScoreBase> previousSnapshot;
        if (publisher.needsPreviousSnapshot()) {
            previousSnapshot = trustRepo.findAllDetached().stream()
                                        .filter(s -> s.scoreType == ScoreType.GLOBAL)
                                        .collect(Collectors.toMap(s -> s.actorId, s -> s));
        } else {
            previousSnapshot = Map.of();
        }

        List<LedgerEntry> allEvents = ledgerRepo.findAllEvents();
        Map<String, List<LedgerEntry>> byActor = allEvents.stream()
                                                          .filter(e -> e.actorId != null)
                                                          .collect(Collectors.groupingBy(e -> e.actorId));

        if (properties.bootstrap().enabled()) {
            Set<String> existingActors = trustRepo.findAll().stream()
                                                  .map(s -> s.actorId)
                                                  .collect(Collectors.toSet());
            Set<String> newActors = new LinkedHashSet<>(byActor.keySet());
            newActors.removeAll(existingActors);
            if (!newActors.isEmpty()) {
                bootstrapService.bootstrapIfNew(newActors);
            }
        }

        Instant now = Instant.now();

        Set<UUID> entryIds = allEvents.stream()
                                      .map(e -> e.id)
                                      .collect(Collectors.toSet());
        @SuppressWarnings("unchecked")
        Map<UUID, List<LedgerAttestation>> attestationsByEntry =
                (Map<UUID, List<LedgerAttestation>>) (Map<?, ?>) ledgerRepo.findAttestationsForEntries(entryIds);

        // EigenTrust pass (before per-actor loop)
        Map<String, Double> eigenScores = Map.of();
        if (properties.eigentrust().enabled()) {
            eigenScores = runEigenTrustPass(allEvents, attestationsByEntry);
        }

        // Population fit
        PopulationFit populationFit = PopulationFit.INSUFFICIENT;
        if (!eigenScores.isEmpty()) {
            double sigmaLog = EigenTrustPriorDeriver.computeSigmaLog(eigenScores);
            List<Double> filteredScores = trustRepo.findAll().stream()
                                                   .filter(s -> s.scoreType == ScoreType.GLOBAL)
                                                   .filter(s -> (s.attestationPositive + s.attestationNegative) >= 5)
                                                   .map(s -> s.trustScore)
                                                   .toList();
            populationFit = EigenTrustPriorDeriver.fitPopulation(
                    filteredScores, sigmaLog, filteredScores.size(),
                    properties.eigentrust().priorStrengthMax());
            java.util.logging.Logger.getLogger(TrustScoreComputationService.class.getName())
                                    .info("EigenTrust population fit: kappa=" + populationFit.kappa()
                                          + " mean=" + populationFit.populationMean()
                                          + " k=" + populationFit.sensitivityK()
                                          + " sufficient=" + populationFit.sufficient());
        }

        // Per-actor loop with derived priors
        Map<String, BetaPrior> priorMap = new LinkedHashMap<>();
        for (Map.Entry<String, List<LedgerEntry>> actorEntry : byActor.entrySet()) {
            String            actorId   = actorEntry.getKey();
            List<LedgerEntry> decisions = actorEntry.getValue();

            BetaPrior prior = BetaPrior.UNINFORMED;
            if (eigenScores.containsKey(actorId) && populationFit.sufficient()) {
                prior = EigenTrustPriorDeriver.derivePrior(
                        eigenScores.get(actorId), eigenScores.size(), populationFit);
                priorMap.put(actorId, prior);
            }

            Set<UUID> actorEntryIds = decisions.stream()
                                               .map(e -> e.id).collect(Collectors.toSet());
            Map<UUID, List<LedgerAttestation>> actorAttestationsByEntry = new LinkedHashMap<>();
            for (UUID eid : actorEntryIds) {
                if (attestationsByEntry.containsKey(eid)) {
                    actorAttestationsByEntry.put(eid, attestationsByEntry.get(eid));
                }
            }

            perActorComputer.computeForActor(actorId, decisions, actorAttestationsByEntry, now, prior);
            notifyCallbacks(actorId, decisions, actorAttestationsByEntry);
        }

        List<ActorTrustScoreBase> currentScores = trustRepo.findAllDetached();
        publisher.publish(currentScores, previousSnapshot, now);

        int retentionDays = properties.snapshot().retentionDays();
        if (retentionDays > 0) {
            snapshotRepo.deleteOlderThan(now.minus(retentionDays, java.time.temporal.ChronoUnit.DAYS));
        }

        return new ComputationResult(Map.copyOf(priorMap));
    }

    private void notifyCallbacks(String actorId,
                                 List<LedgerEntry> decisions,
                                 Map<UUID, List<LedgerAttestation>> attestationsByEntry) {
        for (TrustComputationCallback callback : callbacks) {
            try {
                callback.afterActorComputation(actorId, decisions, attestationsByEntry);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "TrustComputationCallback " + callback.getClass().getName()
                                       + " failed for actor " + actorId, e);
            }
        }
    }

    private Map<String, Double> runEigenTrustPass(List<LedgerEntry> allEvents,
                                                  Map<UUID, List<LedgerAttestation>> attestationsByEntry) {
        Map<UUID, String> entryActorIndex = allEvents.stream()
                                                     .filter(e -> e.actorId != null)
                                                     .collect(Collectors.toMap(e -> e.id, e -> e.actorId));

        List<LedgerAttestation> allAttestations = attestationsByEntry.values().stream()
                                                                     .flatMap(List::stream)
                                                                     .collect(Collectors.toList());

        Set<String> preTrustedActors = properties.eigentrust().preTrustedActors()
                                                 .map(LinkedHashSet::new)
                                                 .orElseGet(LinkedHashSet::new);

        Instant now = Instant.now();

        Map<UUID, Double> relevanceMap = relevanceComposer.assess(
                EigenTrustEdgeWeights.buildRelevanceContexts(allAttestations, entryActorIndex));

        Map<UUID, Double> edgeWeights = EigenTrustEdgeWeights.compute(
                allAttestations, decayFunction, relevanceMap, now);

        return eigenTrustComputer.compute(
                allAttestations, entryActorIndex, preTrustedActors, edgeWeights);
    }

}
