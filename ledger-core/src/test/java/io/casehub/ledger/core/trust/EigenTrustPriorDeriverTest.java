package io.casehub.ledger.core.trust;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class EigenTrustPriorDeriverTest {

    private static final double KAPPA_MAX = 50.0;
    private static final int    MIN_POP   = 10;

    // ── derivePrior ────────────────────────────────────────────────

    @Test
    void uniformScore_producesNeutralPrior() {
        int actorCount = 100;
        double eigenScore = 1.0 / actorCount;
        PopulationFit fit = new PopulationFit(10.0, 0.5, 2.0, true);

        BetaPrior prior = EigenTrustPriorDeriver.derivePrior(eigenScore, actorCount, fit);

        assertThat(prior.alpha()).isCloseTo(prior.beta(), within(0.001));
        double priorMean = prior.alpha() / (prior.alpha() + prior.beta());
        assertThat(priorMean).isCloseTo(0.5, within(0.001));
    }

    @Test
    void aboveUniform_producesPositivePrior() {
        int actorCount = 100;
        double eigenScore = 3.0 / actorCount;
        PopulationFit fit = new PopulationFit(10.0, 0.5, 2.0, true);

        BetaPrior prior = EigenTrustPriorDeriver.derivePrior(eigenScore, actorCount, fit);

        double priorMean = prior.alpha() / (prior.alpha() + prior.beta());
        assertThat(priorMean).isGreaterThan(0.5);
    }

    @Test
    void belowUniform_producesNegativePrior() {
        int actorCount = 100;
        double eigenScore = 0.3 / actorCount;
        PopulationFit fit = new PopulationFit(10.0, 0.5, 2.0, true);

        BetaPrior prior = EigenTrustPriorDeriver.derivePrior(eigenScore, actorCount, fit);

        double priorMean = prior.alpha() / (prior.alpha() + prior.beta());
        assertThat(priorMean).isLessThan(0.5);
    }

    @Test
    void insufficientFit_returnsUninformed() {
        BetaPrior prior = EigenTrustPriorDeriver.derivePrior(
                0.01, 100, PopulationFit.INSUFFICIENT);

        assertThat(prior).isSameAs(BetaPrior.UNINFORMED);
    }

    @Test
    void zeroKappa_returnsUninformed() {
        PopulationFit fit = new PopulationFit(0.0, 0.5, 2.0, true);

        BetaPrior prior = EigenTrustPriorDeriver.derivePrior(0.01, 100, fit);

        assertThat(prior).isSameAs(BetaPrior.UNINFORMED);
    }

    // ── fitPopulation ──────────────────────────────────────────────

    @Test
    void sufficientPopulation_producesPositiveKappa() {
        List<Double> scores = IntStream.range(0, 20)
                .mapToObj(i -> 0.5 + (i - 10) * 0.02)
                .toList();

        PopulationFit fit = EigenTrustPriorDeriver.fitPopulation(
                scores, 1.0, scores.size(), KAPPA_MAX);

        assertThat(fit.sufficient()).isTrue();
        assertThat(fit.kappa()).isGreaterThan(0.0);
    }

    @Test
    void insufficientPopulation_returnsInsufficientFit() {
        List<Double> scores = List.of(0.5, 0.6, 0.7);

        PopulationFit fit = EigenTrustPriorDeriver.fitPopulation(
                scores, 1.0, scores.size(), KAPPA_MAX);

        assertThat(fit.sufficient()).isFalse();
    }

    @Test
    void zeroVariance_returnsInsufficientFit() {
        List<Double> scores = Collections.nCopies(20, 0.5);

        PopulationFit fit = EigenTrustPriorDeriver.fitPopulation(
                scores, 1.0, scores.size(), KAPPA_MAX);

        assertThat(fit.sufficient()).isFalse();
    }

    @Test
    void coldStartRamp_reducesEffectiveKappa() {
        List<Double> scores = IntStream.range(0, 12)
                .mapToObj(i -> 0.5 + (i - 6) * 0.03)
                .toList();

        PopulationFit fit = EigenTrustPriorDeriver.fitPopulation(
                scores, 1.0, scores.size(), KAPPA_MAX);

        assertThat(fit.sufficient()).isTrue();
        double ramp = Math.min(1.0, Math.max(0.0, (12.0 - MIN_POP) / MIN_POP));
        double ceiling = KAPPA_MAX * ramp;
        assertThat(fit.kappa()).isLessThanOrEqualTo(ceiling + 0.001);
    }

    @Test
    void highVariancePopulation_producesLowerSensitivityK() {
        PopulationFit highVar = EigenTrustPriorDeriver.fitPopulation(
                List.of(0.1, 0.9, 0.2, 0.8, 0.15, 0.85, 0.25, 0.75, 0.3, 0.7),
                2.0, 10, KAPPA_MAX);
        PopulationFit lowVar = EigenTrustPriorDeriver.fitPopulation(
                List.of(0.49, 0.51, 0.48, 0.52, 0.49, 0.51, 0.48, 0.52, 0.50, 0.50),
                0.3, 10, KAPPA_MAX);

        assertThat(highVar.sensitivityK()).isLessThan(lowVar.sensitivityK());
    }

    @Test
    void sigmaMinFloor_preventsNoiseAmplification() {
        PopulationFit fit = EigenTrustPriorDeriver.fitPopulation(
                List.of(0.49, 0.51, 0.48, 0.52, 0.49, 0.51, 0.48, 0.52, 0.50, 0.50),
                0.01, 10, KAPPA_MAX);

        assertThat(fit.sensitivityK()).isLessThanOrEqualTo(1.0 / 0.5 + 0.001);
    }

    // ── computeSigmaLog ───────────────────────────────────────────

    @Test
    void computeSigmaLog_emptyMap_returnsZero() {
        assertThat(EigenTrustPriorDeriver.computeSigmaLog(java.util.Map.of()))
                .isCloseTo(0.0, within(1e-9));
    }

    @Test
    void computeSigmaLog_singleActor_returnsZero() {
        assertThat(EigenTrustPriorDeriver.computeSigmaLog(java.util.Map.of("alice", 1.0)))
                .isCloseTo(0.0, within(1e-9));
    }

    @Test
    void computeSigmaLog_uniformScores_returnsZero() {
        assertThat(EigenTrustPriorDeriver.computeSigmaLog(
                java.util.Map.of("a", 0.25, "b", 0.25, "c", 0.25, "d", 0.25)))
                .isCloseTo(0.0, within(1e-9));
    }

    @Test
    void computeSigmaLog_skewedDistribution_returnsPositive() {
        assertThat(EigenTrustPriorDeriver.computeSigmaLog(
                java.util.Map.of("a", 0.5, "b", 0.3, "c", 0.15, "d", 0.05)))
                .isGreaterThan(0.0);
    }
}
