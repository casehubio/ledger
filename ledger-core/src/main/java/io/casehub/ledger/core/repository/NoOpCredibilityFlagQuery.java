package io.casehub.ledger.core.repository;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.spi.CredibilityFlagQuery;

import java.time.Instant;
import java.util.Map;

/**
 * No-op {@link CredibilityFlagQuery} — returns empty results.
 *
 * <p>Framework modules wrap this with their DI annotations:
 * Quarkus {@code @DefaultBean}, Spring {@code @ConditionalOnMissingBean}.
 */
public class NoOpCredibilityFlagQuery implements CredibilityFlagQuery {

    @Override
    public Map<CredibilityFlag, Long> countByFlag(String tenancyId, Instant since) {
        return Map.of();
    }
}
