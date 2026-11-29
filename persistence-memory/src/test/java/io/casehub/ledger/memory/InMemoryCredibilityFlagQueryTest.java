package io.casehub.ledger.memory;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.model.LedgerEntryType;
import io.casehub.ledger.api.spi.CredibilityFlagQuery;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static io.casehub.platform.api.identity.TenancyConstants.DEFAULT_TENANT_ID;
import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class InMemoryCredibilityFlagQueryTest {

    @Inject
    InMemoryLedgerEntryRepository repo;

    @Inject
    CredibilityFlagQuery query;

    @BeforeEach
    void setUp() {
        repo.clear();
    }

    @Test
    void countByFlag_noFlaggedAttestations_returnsEmpty() {
        UUID subjectId = UUID.randomUUID();
        var entry = MemoryTestEntry.of(subjectId, LedgerEntryType.EVENT);
        repo.save(entry, DEFAULT_TENANT_ID);

        var att = LedgerAttestationAccessor.create(entry.getId(), subjectId, "agent-a", "*");
        repo.saveAttestation(att, DEFAULT_TENANT_ID);

        Map<CredibilityFlag, Long> result = query.countByFlag(DEFAULT_TENANT_ID, Instant.EPOCH);
        assertThat(result).isEmpty();
    }

    @Test
    void countByFlag_singleFlag_returnsCorrectCount() {
        UUID subjectId = UUID.randomUUID();
        var entry = MemoryTestEntry.of(subjectId, LedgerEntryType.EVENT);
        repo.save(entry, DEFAULT_TENANT_ID);

        Instant now = Instant.now();
        var att = LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-a", "*",
                "COLLUSION_SUSPECT", now);
        repo.saveAttestation(att, DEFAULT_TENANT_ID);

        Map<CredibilityFlag, Long> result = query.countByFlag(DEFAULT_TENANT_ID, now.minusSeconds(1));
        assertThat(result).containsExactly(
                Map.entry(CredibilityFlag.COLLUSION_SUSPECT, 1L));
    }

    @Test
    void countByFlag_multipleFlags_countsEach() {
        UUID subjectId = UUID.randomUUID();
        var entry = MemoryTestEntry.of(subjectId, LedgerEntryType.EVENT);
        repo.save(entry, DEFAULT_TENANT_ID);

        Instant now = Instant.now();
        var att = LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-a", "*",
                "COLLUSION_SUSPECT,SUPPRESSED", now);
        repo.saveAttestation(att, DEFAULT_TENANT_ID);

        Map<CredibilityFlag, Long> result = query.countByFlag(DEFAULT_TENANT_ID, now.minusSeconds(1));
        assertThat(result)
                .containsEntry(CredibilityFlag.COLLUSION_SUSPECT, 1L)
                .containsEntry(CredibilityFlag.SUPPRESSED, 1L)
                .hasSize(2);
    }

    @Test
    void countByFlag_multipleAttestationsSameFlag_aggregates() {
        UUID subjectId = UUID.randomUUID();
        var entry = MemoryTestEntry.of(subjectId, LedgerEntryType.EVENT);
        repo.save(entry, DEFAULT_TENANT_ID);

        Instant now = Instant.now();
        repo.saveAttestation(LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-a", "*",
                "COLLUSION_SUSPECT", now), DEFAULT_TENANT_ID);
        repo.saveAttestation(LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-b", "*",
                "COLLUSION_SUSPECT", now), DEFAULT_TENANT_ID);

        Map<CredibilityFlag, Long> result = query.countByFlag(DEFAULT_TENANT_ID, now.minusSeconds(1));
        assertThat(result).containsExactly(
                Map.entry(CredibilityFlag.COLLUSION_SUSPECT, 2L));
    }

    @Test
    void countByFlag_filtersBySince() {
        UUID subjectId = UUID.randomUUID();
        var entry = MemoryTestEntry.of(subjectId, LedgerEntryType.EVENT);
        repo.save(entry, DEFAULT_TENANT_ID);

        Instant old = Instant.parse("2024-01-01T00:00:00Z");
        Instant recent = Instant.parse("2026-11-01T00:00:00Z");

        repo.saveAttestation(LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-a", "*",
                "SUPPRESSED", old), DEFAULT_TENANT_ID);
        repo.saveAttestation(LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-b", "*",
                "COLLUSION_SUSPECT", recent), DEFAULT_TENANT_ID);

        Map<CredibilityFlag, Long> result = query.countByFlag(DEFAULT_TENANT_ID, Instant.parse("2026-01-01T00:00:00Z"));
        assertThat(result).containsExactly(
                Map.entry(CredibilityFlag.COLLUSION_SUSPECT, 1L));
    }

    @Test
    void countByFlag_filtersByTenancy() {
        UUID subjectId = UUID.randomUUID();
        var entry = MemoryTestEntry.of(subjectId, LedgerEntryType.EVENT);
        repo.save(entry, DEFAULT_TENANT_ID);

        Instant now = Instant.now();
        repo.saveAttestation(LedgerAttestationAccessor.createWithFlags(
                entry.getId(), subjectId, "agent-a", "*",
                "SUPPRESSED", now), DEFAULT_TENANT_ID);

        Map<CredibilityFlag, Long> result = query.countByFlag("other-tenant", now.minusSeconds(1));
        assertThat(result).isEmpty();
    }
}
