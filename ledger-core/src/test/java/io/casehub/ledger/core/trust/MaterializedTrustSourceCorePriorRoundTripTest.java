package io.casehub.ledger.core.trust;

import io.casehub.ledger.api.model.ActorTrustScoreBase;
import io.casehub.ledger.api.model.PriorSource;
import io.casehub.ledger.api.model.ScoreType;
import io.casehub.ledger.api.model.TrustScoreDetail;
import io.casehub.ledger.api.spi.ActorTrustScoreRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MaterializedTrustSourceCorePriorRoundTripTest {

    @Test
    void eigenTrustPrior_roundTrips_throughGlobalScoreDetail() {
        final ActorTrustScoreRepository repo = mock(ActorTrustScoreRepository.class);
        final ActorTrustScoreBase score = new ActorTrustScoreBase();
        score.actorId = "alice";
        score.scoreType = ScoreType.GLOBAL;
        score.trustScore = 0.72;
        score.attestationPositive = 8;
        score.attestationNegative = 2;
        score.priorSource = "EIGENTRUST_NETWORK";
        score.priorAlpha = 3.0;
        score.priorBeta = 1.0;
        score.lastComputedAt = Instant.now();
        when(repo.findByActorId("alice")).thenReturn(Optional.of(score));

        final MaterializedTrustSourceCore core = new MaterializedTrustSourceCore(repo);
        final Optional<TrustScoreDetail> detail = core.globalScoreDetail("alice");

        assertThat(detail).isPresent();
        assertThat(detail.get().priorSource()).isEqualTo(PriorSource.EIGENTRUST_NETWORK);
        assertThat(detail.get().priorMean()).isCloseTo(0.75, within(0.001));
        assertThat(detail.get().priorAlpha()).isEqualTo(3.0);
        assertThat(detail.get().priorBeta()).isEqualTo(1.0);
    }

    @Test
    void uninformedPrior_roundTrips_withExplicitSource() {
        final ActorTrustScoreRepository repo = mock(ActorTrustScoreRepository.class);
        final ActorTrustScoreBase score = new ActorTrustScoreBase();
        score.actorId = "bob";
        score.scoreType = ScoreType.GLOBAL;
        score.trustScore = 0.5;
        score.attestationPositive = 0;
        score.attestationNegative = 0;
        score.priorSource = "UNINFORMED";
        score.priorAlpha = 1.0;
        score.priorBeta = 1.0;
        score.lastComputedAt = Instant.now();
        when(repo.findByActorId("bob")).thenReturn(Optional.of(score));

        final MaterializedTrustSourceCore core = new MaterializedTrustSourceCore(repo);
        final Optional<TrustScoreDetail> detail = core.globalScoreDetail("bob");

        assertThat(detail).isPresent();
        assertThat(detail.get().priorSource()).isEqualTo(PriorSource.UNINFORMED);
        assertThat(detail.get().priorMean()).isCloseTo(0.5, within(0.001));
        assertThat(detail.get().priorAlpha()).isEqualTo(1.0);
        assertThat(detail.get().priorBeta()).isEqualTo(1.0);
    }

    @Test
    void nullPriorFields_returnsNullInDetail() {
        final ActorTrustScoreRepository repo = mock(ActorTrustScoreRepository.class);
        final ActorTrustScoreBase score = new ActorTrustScoreBase();
        score.actorId = "carol";
        score.scoreType = ScoreType.GLOBAL;
        score.trustScore = 0.65;
        score.attestationPositive = 5;
        score.attestationNegative = 2;
        score.priorSource = null;
        score.priorAlpha = null;
        score.priorBeta = null;
        score.lastComputedAt = Instant.now();
        when(repo.findByActorId("carol")).thenReturn(Optional.of(score));

        final MaterializedTrustSourceCore core = new MaterializedTrustSourceCore(repo);
        final Optional<TrustScoreDetail> detail = core.globalScoreDetail("carol");

        assertThat(detail).isPresent();
        assertThat(detail.get().priorSource()).isNull();
        assertThat(detail.get().priorMean()).isNull();
        assertThat(detail.get().priorAlpha()).isNull();
        assertThat(detail.get().priorBeta()).isNull();
    }

    @Test
    void priorMean_computedFromAlphaBeta() {
        final ActorTrustScoreRepository repo = mock(ActorTrustScoreRepository.class);
        final ActorTrustScoreBase score = new ActorTrustScoreBase();
        score.actorId = "dave";
        score.scoreType = ScoreType.GLOBAL;
        score.trustScore = 0.8;
        score.attestationPositive = 12;
        score.attestationNegative = 3;
        score.priorSource = "EIGENTRUST_NETWORK";
        score.priorAlpha = 7.0;
        score.priorBeta = 3.0;
        score.lastComputedAt = Instant.now();
        when(repo.findByActorId("dave")).thenReturn(Optional.of(score));

        final MaterializedTrustSourceCore core = new MaterializedTrustSourceCore(repo);
        final Optional<TrustScoreDetail> detail = core.globalScoreDetail("dave");

        assertThat(detail).isPresent();
        assertThat(detail.get().priorMean()).isCloseTo(0.7, within(0.001));
    }
}
