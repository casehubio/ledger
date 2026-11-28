package io.casehub.ledger.core.trust;

public record BetaPrior(double alpha, double beta) {

    public static final BetaPrior UNINFORMED = new BetaPrior(1.0, 1.0);

    public BetaPrior {
        if (alpha <= 0 || beta <= 0 || !Double.isFinite(alpha) || !Double.isFinite(beta)) {
            throw new IllegalArgumentException(
                    "BetaPrior requires finite positive alpha and beta, got alpha=" + alpha + " beta=" + beta);
        }
    }
}
