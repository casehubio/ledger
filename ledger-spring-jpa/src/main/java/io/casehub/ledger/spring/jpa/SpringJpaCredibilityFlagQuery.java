package io.casehub.ledger.spring.jpa;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.spi.CredibilityFlagQuery;
import io.casehub.ledger.core.repository.CredibilityFlagParser;
import jakarta.persistence.EntityManager;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class SpringJpaCredibilityFlagQuery implements CredibilityFlagQuery {

    private final EntityManager em;

    public SpringJpaCredibilityFlagQuery(EntityManager em) {
        this.em = em;
    }

    @Override
    public Map<CredibilityFlag, Long> countByFlag(String tenancyId, Instant since) {
        List<String> flagStrings = em.createNamedQuery("LedgerAttestation.findCredibilityFlagsSince", String.class)
                .setParameter("tenancyId", tenancyId)
                .setParameter("since", since)
                .getResultList();

        Map<CredibilityFlag, Long> counts = CredibilityFlagParser.newCountsMap();
        for (String s : flagStrings) {
            CredibilityFlagParser.parseAndCount(s, counts);
        }
        return counts;
    }
}
