package io.casehub.ledger.core.trust;

import io.casehub.ledger.api.model.ActorTrustScoreBase;
import io.casehub.ledger.api.model.ScoreType;
import io.casehub.ledger.api.spi.ActorTrustScoreRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EigenTrustPriorCacheTest {

    @Test
    void getPrior_afterReplaceAll_returnsBatchValue() {
        var repo = mock(ActorTrustScoreRepository.class);
        when(repo.findAll()).thenReturn(List.of());
        var cache = new EigenTrustPriorCache(repo);

        cache.replaceAll(Map.of("alice", new BetaPrior(3.0, 1.0)));

        BetaPrior prior = cache.getPrior("alice");
        assertThat(prior.alpha()).isCloseTo(3.0, within(1e-9));
        assertThat(prior.beta()).isCloseTo(1.0, within(1e-9));
    }

    @Test
    void getPrior_unknownActor_returnsUninformed() {
        var repo = mock(ActorTrustScoreRepository.class);
        when(repo.findAll()).thenReturn(List.of());
        var cache = new EigenTrustPriorCache(repo);
        cache.replaceAll(Map.of());

        BetaPrior prior = cache.getPrior("unknown");

        assertThat(prior).isSameAs(BetaPrior.UNINFORMED);
    }

    @Test
    void lazyLoad_fromDbOnFirstAccess() {
        var repo = mock(ActorTrustScoreRepository.class);
        ActorTrustScoreBase score = new ActorTrustScoreBase();
        score.actorId = "alice";
        score.scoreType = ScoreType.GLOBAL;
        score.priorSource = "EIGENTRUST_NETWORK";
        score.priorAlpha = 4.0;
        score.priorBeta = 2.0;
        when(repo.findAll()).thenReturn(List.of(score));

        var cache = new EigenTrustPriorCache(repo);
        BetaPrior prior = cache.getPrior("alice");

        assertThat(prior.alpha()).isCloseTo(4.0, within(1e-9));
        assertThat(prior.beta()).isCloseTo(2.0, within(1e-9));
    }

    @Test
    void replaceAll_takesPrecedence_overLazyLoad() {
        var repo = mock(ActorTrustScoreRepository.class);
        ActorTrustScoreBase dbScore = new ActorTrustScoreBase();
        dbScore.actorId = "alice";
        dbScore.scoreType = ScoreType.GLOBAL;
        dbScore.priorSource = "EIGENTRUST_NETWORK";
        dbScore.priorAlpha = 4.0;
        dbScore.priorBeta = 2.0;
        when(repo.findAll()).thenReturn(List.of(dbScore));

        var cache = new EigenTrustPriorCache(repo);
        cache.replaceAll(Map.of("alice", new BetaPrior(5.0, 1.0)));

        BetaPrior prior = cache.getPrior("alice");
        assertThat(prior.alpha()).isCloseTo(5.0, within(1e-9));
    }
}
