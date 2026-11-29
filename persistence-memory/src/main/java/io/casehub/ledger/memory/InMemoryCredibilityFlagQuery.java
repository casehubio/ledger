package io.casehub.ledger.memory;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.model.LedgerEntry;
import io.casehub.ledger.api.spi.CredibilityFlagQuery;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Alternative
@Priority(1)
@ApplicationScoped
public class InMemoryCredibilityFlagQuery implements CredibilityFlagQuery {

    private final InMemoryLedgerEntryRepository entryRepository;

    @Inject
    public InMemoryCredibilityFlagQuery(InMemoryLedgerEntryRepository entryRepository) {
        this.entryRepository = entryRepository;
    }

    @Override
    public Map<CredibilityFlag, Long> countByFlag(String tenancyId, Instant since) {
        Set<UUID> tenantEntryIds = entryRepository.allEntries().stream()
                .filter(e -> tenancyId.equals(e.tenancyId))
                .map(e -> e.id)
                .collect(Collectors.toSet());

        Map<CredibilityFlag, Long> counts = new EnumMap<>(CredibilityFlag.class);
        for (var a : entryRepository.allAttestations()) {
            if (!tenantEntryIds.contains(a.ledgerEntryId)) continue;
            if (a.occurredAt.isBefore(since)) continue;
            if (a.credibilityFlags == null || a.credibilityFlags.isEmpty()) continue;
            for (String flag : a.credibilityFlags.split(",")) {
                String trimmed = flag.trim();
                if (!trimmed.isEmpty()) {
                    counts.merge(CredibilityFlag.valueOf(trimmed), 1L, Long::sum);
                }
            }
        }
        return counts;
    }
}
