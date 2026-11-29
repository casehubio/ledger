package io.casehub.ledger.memory;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.spi.CredibilityFlagQuery;
import io.casehub.ledger.core.repository.CredibilityFlagParser;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import jakarta.inject.Inject;

import java.time.Instant;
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

        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        for (var a : entryRepository.allAttestations()) {
            if (!tenantEntryIds.contains(a.ledgerEntryId)) continue;
            if (a.occurredAt.isBefore(since)) continue;
            CredibilityFlagParser.parseAndCount(a.credibilityFlags, counts);
        }
        return counts;
    }
}
