package io.casehub.ledger.api.spi;

import io.casehub.ledger.api.model.CredibilityFlag;

import java.time.Instant;
import java.util.Map;

/**
 * Query SPI for credibility flag distribution within a time window.
 * Returns counts of attestations per {@link CredibilityFlag} value.
 */
public interface CredibilityFlagQuery {

    /**
     * Count attestations by credibility flag within the given time window.
     * Only attestations with non-null credibility flags are counted.
     * An attestation with multiple flags contributes to each flag's count.
     *
     * @param tenancyId tenant scope
     * @param since     time window start (inclusive)
     * @return flag → count; flags with zero occurrences are omitted
     */
    Map<CredibilityFlag, Long> countByFlag(String tenancyId, Instant since);
}
