package io.casehub.ledger.core.trust;

import java.util.List;

public final class EigenTrustPriorDeriver {

    static final int    MIN_POPULATION = 10;
    static final double SIGMA_MIN      = 0.5;
    static final double SCALING_C      = 1.0;

    private EigenTrustPriorDeriver() {}

    public static PopulationFit fitPopulation(final List<Double> currentScores,
                                               final double eigenTrustSigmaLog,
                                               final int populationSize,
                                               final double kappaMax) {
        if (currentScores.size() < MIN_POPULATION) {
            return PopulationFit.INSUFFICIENT;
        }

        double sum = 0.0;
        for (final double s : currentScores) {
            sum += s;
        }
        final double mean = sum / currentScores.size();

        double sumSqDiff = 0.0;
        for (final double s : currentScores) {
            final double diff = s - mean;
            sumSqDiff += diff * diff;
        }
        final double variance = sumSqDiff / currentScores.size();

        if (variance <= 0.0 || variance >= mean * (1.0 - mean)) {
            return new PopulationFit(0.0, mean, SCALING_C / Math.max(eigenTrustSigmaLog, SIGMA_MIN), false);
        }

        final double fittedKappa = mean * (1.0 - mean) / variance - 1.0;
        if (fittedKappa <= 0.0) {
            return new PopulationFit(0.0, mean, SCALING_C / Math.max(eigenTrustSigmaLog, SIGMA_MIN), false);
        }

        final double ramp = Math.min(1.0, Math.max(0.0,
                (double) (populationSize - MIN_POPULATION) / MIN_POPULATION));
        final double effectiveKappa = Math.min(fittedKappa, kappaMax * ramp);

        final double sigmaEff = Math.max(eigenTrustSigmaLog, SIGMA_MIN);
        final double sensitivityK = SCALING_C / sigmaEff;

        return new PopulationFit(effectiveKappa, mean, sensitivityK, effectiveKappa > 0.0);
    }

    public static BetaPrior derivePrior(final double eigenScore,
                                         final int actorCount,
                                         final PopulationFit fit) {
        if (!fit.sufficient() || fit.kappa() <= 0.0) {
            return BetaPrior.UNINFORMED;
        }

        final double deviation = eigenScore * actorCount;
        final double logDev = Math.log(Math.max(deviation, 1e-15));
        final double priorMean = 1.0 / (1.0 + Math.exp(-fit.sensitivityK() * logDev));

        final double alpha = priorMean * fit.kappa();
        final double beta = (1.0 - priorMean) * fit.kappa();

        return new BetaPrior(alpha, beta);
    }

    public static double computeSigmaLog(final java.util.Map<String, Double> eigenScores) {
        if (eigenScores.isEmpty()) {
            return 0.0;
        }
        final int n = eigenScores.size();
        double sum = 0.0;
        for (final double score : eigenScores.values()) {
            sum += Math.log(Math.max(score * n, 1e-15));
        }
        final double mean = sum / n;
        double sumSqDiff = 0.0;
        for (final double score : eigenScores.values()) {
            final double diff = Math.log(Math.max(score * n, 1e-15)) - mean;
            sumSqDiff += diff * diff;
        }
        return Math.sqrt(sumSqDiff / n);
    }
}
