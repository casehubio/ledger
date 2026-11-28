package io.casehub.ledger.core.trust;

public record PopulationFit(double kappa, double populationMean,
                             double sensitivityK, boolean sufficient) {
    public static final PopulationFit INSUFFICIENT =
            new PopulationFit(0.0, 0.5, 1.0, false);
}
