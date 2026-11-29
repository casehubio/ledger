package io.casehub.ledger.core.repository;

import io.casehub.ledger.api.model.CredibilityFlag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoOpCredibilityFlagQueryTest {

    @Test
    void countByFlag_returnsEmptyMap() {
        var query = new NoOpCredibilityFlagQuery();
        Map<CredibilityFlag, Long> result = query.countByFlag("tenant-1", Instant.EPOCH);
        assertEquals(Map.of(), result);
    }
}
