package io.casehub.ledger.api.model;

public record TrustScoreDetail(
        double score,
        TrustAlgorithm algorithm,
        int directAttestationCount,
        double dataSufficiency,
        PriorSource priorSource,
        Double priorMean,
        Double priorAlpha,
        Double priorBeta) {
}
