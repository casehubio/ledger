package io.casehub.ledger.runtime.repository.jpa;

import io.casehub.ledger.api.model.CredibilityFlag;
import io.casehub.ledger.api.spi.CredibilityFlagQuery;
import io.casehub.ledger.core.repository.CredibilityFlagParser;
import io.casehub.ledger.jpa.LedgerPersistenceUnit;
import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@ApplicationScoped
@DefaultBean
public class JpaCredibilityFlagQuery implements CredibilityFlagQuery {

    @Inject
    @LedgerPersistenceUnit
    EntityManager em;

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
