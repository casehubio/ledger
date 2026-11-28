package io.casehub.ledger.core.trust;

import io.casehub.ledger.api.model.ActorTrustScoreBase;
import io.casehub.ledger.api.model.ScoreType;
import io.casehub.ledger.api.spi.ActorTrustScoreRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class EigenTrustPriorCache {

    private static final Map<String, BetaPrior> EMPTY_SENTINEL = Map.of();
    private final AtomicReference<Map<String, BetaPrior>> cache =
            new AtomicReference<>(EMPTY_SENTINEL);
    private final ActorTrustScoreRepository repository;

    public EigenTrustPriorCache(final ActorTrustScoreRepository repository) {
        this.repository = repository;
    }

    public BetaPrior getPrior(final String actorId) {
        Map<String, BetaPrior> map = cache.get();
        if (map == EMPTY_SENTINEL) {
            map = loadFromDb();
        }
        return map.getOrDefault(actorId, BetaPrior.UNINFORMED);
    }

    public void replaceAll(final Map<String, BetaPrior> priors) {
        cache.set(Map.copyOf(priors));
    }

    private Map<String, BetaPrior> loadFromDb() {
        Map<String, BetaPrior> loaded = new LinkedHashMap<>();
        for (ActorTrustScoreBase score : repository.findAll()) {
            if (score.scoreType == ScoreType.GLOBAL
                    && score.priorAlpha != null && score.priorBeta != null
                    && score.priorAlpha > 0 && score.priorBeta > 0) {
                loaded.put(score.actorId, new BetaPrior(score.priorAlpha, score.priorBeta));
            }
        }
        cache.compareAndSet(EMPTY_SENTINEL, Map.copyOf(loaded));
        return cache.get();
    }
}
