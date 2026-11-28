package io.casehub.ledger.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TrustScoreDetailTest {

    @Test
    void recordFieldsAreAccessible() {
        final TrustScoreDetail detail = new TrustScoreDetail(
                0.75, TrustAlgorithm.BETA, 12, 0.9,
                null, null, null, null);

        assertThat(detail.score()).isEqualTo(0.75);
        assertThat(detail.algorithm()).isEqualTo(TrustAlgorithm.BETA);
        assertThat(detail.directAttestationCount()).isEqualTo(12);
        assertThat(detail.dataSufficiency()).isEqualTo(0.9);
        assertThat(detail.priorSource()).isNull();
        assertThat(detail.priorMean()).isNull();
        assertThat(detail.priorAlpha()).isNull();
        assertThat(detail.priorBeta()).isNull();
    }

    @Test
    void eigenTrustPriorDetail() {
        final TrustScoreDetail detail = new TrustScoreDetail(
                0.65, TrustAlgorithm.BETA, 5, 0.4,
                PriorSource.EIGENTRUST_NETWORK, 0.6, 3.0, 2.0);

        assertThat(detail.priorSource()).isEqualTo(PriorSource.EIGENTRUST_NETWORK);
        assertThat(detail.priorMean()).isEqualTo(0.6);
        assertThat(detail.priorAlpha()).isEqualTo(3.0);
        assertThat(detail.priorBeta()).isEqualTo(2.0);
    }

    @Test
    void unknownAttestationCount_isNegativeOne() {
        final TrustScoreDetail detail = new TrustScoreDetail(
                0.5, TrustAlgorithm.BETA, -1, 0.0,
                PriorSource.UNINFORMED, null, 1.0, 1.0);

        assertThat(detail.directAttestationCount()).isEqualTo(-1);
        assertThat(detail.dataSufficiency()).isEqualTo(0.0);
    }
}
