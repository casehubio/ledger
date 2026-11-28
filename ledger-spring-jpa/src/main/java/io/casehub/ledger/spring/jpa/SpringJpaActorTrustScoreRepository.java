package io.casehub.ledger.spring.jpa;

import io.casehub.ledger.api.model.ActorTrustScoreBase;
import io.casehub.ledger.api.model.ScoreType;
import io.casehub.ledger.api.spi.ActorTrustScoreRepository;
import io.casehub.ledger.jpa.ActorTrustScore;
import io.casehub.platform.api.identity.ActorType;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class SpringJpaActorTrustScoreRepository implements ActorTrustScoreRepository {

    private final EntityManager em;

    public SpringJpaActorTrustScoreRepository(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<ActorTrustScoreBase> findByActorId(String actorId) {
        return em.createNamedQuery("ActorTrustScore.findGlobalByActorId", ActorTrustScore.class)
                .setParameter("actorId", actorId)
                .setParameter("scoreType", ScoreType.GLOBAL)
                .setMaxResults(1).getResultList().stream()
                .<ActorTrustScoreBase>map(s -> s)
                .findFirst();
    }

    @Override
    public Optional<ActorTrustScoreBase> findCapabilityScore(String actorId, String capabilityTag) {
        return em.createNamedQuery("ActorTrustScore.findCapabilityByActorIdAndTag", ActorTrustScore.class)
                .setParameter("actorId", actorId)
                .setParameter("scoreType", ScoreType.CAPABILITY)
                .setParameter("capabilityKey", capabilityTag)
                .setMaxResults(1).getResultList().stream()
                .<ActorTrustScoreBase>map(s -> s)
                .findFirst();
    }

    @Override
    public Optional<ActorTrustScoreBase> findDimensionScore(String actorId, String dimension) {
        return em.createNamedQuery("ActorTrustScore.findDimensionByActorIdAndKey", ActorTrustScore.class)
                .setParameter("actorId", actorId)
                .setParameter("scoreType", ScoreType.DIMENSION)
                .setParameter("dimensionKey", dimension)
                .setMaxResults(1).getResultList().stream()
                .<ActorTrustScoreBase>map(s -> s)
                .findFirst();
    }

    @Override
    public Optional<ActorTrustScoreBase> findCapabilityDimension(String actorId, String capabilityTag, String dimension) {
        return em.createNamedQuery("ActorTrustScore.findCapabilityDimensionByKeys", ActorTrustScore.class)
                .setParameter("actorId", actorId)
                .setParameter("scoreType", ScoreType.CAPABILITY_DIMENSION)
                .setParameter("capabilityKey", capabilityTag)
                .setParameter("dimensionKey", dimension)
                .setMaxResults(1).getResultList().stream()
                .<ActorTrustScoreBase>map(s -> s)
                .findFirst();
    }

    @Override
    public List<ActorTrustScoreBase> findCapabilityDimensions(String actorId, String capabilityTag) {
        return em.createNamedQuery("ActorTrustScore.findCapabilityDimensionsByCapability", ActorTrustScore.class)
                .setParameter("actorId", actorId)
                .setParameter("scoreType", ScoreType.CAPABILITY_DIMENSION)
                .setParameter("capabilityKey", capabilityTag)
                .getResultList().stream().<ActorTrustScoreBase>map(s -> s).toList();
    }

    @Override
    public List<ActorTrustScoreBase> findByActorIdAndScoreType(String actorId, ScoreType scoreType) {
        return em.createNamedQuery("ActorTrustScore.findByActorIdAndScoreType", ActorTrustScore.class)
                .setParameter("actorId", actorId)
                .setParameter("scoreType", scoreType)
                .getResultList().stream().<ActorTrustScoreBase>map(s -> s).toList();
    }

    @Override
    @Transactional
    public void upsert(String actorId, ScoreType scoreType,
                       String capabilityKey, String dimensionKey,
                       ActorType actorType, double trustScore,
                       int decisionCount, int overturnedCount,
                       double alpha, double beta,
                       int attestationPositive, int attestationNegative,
                       Instant lastComputedAt,
                       String priorSource, Double priorAlpha, Double priorBeta) {
        ActorTrustScore score = findExisting(actorId, scoreType, capabilityKey, dimensionKey);
        if (score == null) {
            score               = new ActorTrustScore();
            score.id            = UUID.randomUUID();
            score.actorId       = actorId;
            score.scoreType     = scoreType;
            score.capabilityKey = capabilityKey;
            score.dimensionKey  = dimensionKey;
        }
        score.actorType           = actorType;
        score.trustScore          = trustScore;
        score.alphaValue          = alpha;
        score.betaValue           = beta;
        score.decisionCount       = decisionCount;
        score.overturnedCount     = overturnedCount;
        score.attestationPositive = attestationPositive;
        score.attestationNegative = attestationNegative;
        score.lastComputedAt      = lastComputedAt;
        score.priorSource         = priorSource;
        score.priorAlpha          = priorAlpha;
        score.priorBeta           = priorBeta;
        em.merge(score);
    }

    private ActorTrustScore findExisting(String actorId, ScoreType scoreType,
                                          String capabilityKey, String dimensionKey) {
        return switch (scoreType) {
            case GLOBAL -> (ActorTrustScore) findByActorId(actorId).orElse(null);
            case CAPABILITY -> (ActorTrustScore) findCapabilityScore(actorId, capabilityKey).orElse(null);
            case DIMENSION -> (ActorTrustScore) findDimensionScore(actorId, dimensionKey).orElse(null);
            case CAPABILITY_DIMENSION -> (ActorTrustScore) findCapabilityDimension(actorId, capabilityKey, dimensionKey).orElse(null);
        };
    }

    @Override
    public List<ActorTrustScoreBase> findAll() {
        return em.createNamedQuery("ActorTrustScore.findAll", ActorTrustScore.class)
                .getResultList().stream().<ActorTrustScoreBase>map(s -> s).toList();
    }

    @Override
    public List<ActorTrustScoreBase> findAllDetached() {
        return em.createNamedQuery("ActorTrustScore.findAll", ActorTrustScore.class)
                .getResultList().stream()
                .peek(em::detach)
                .<ActorTrustScoreBase>map(s -> s)
                .toList();
    }

    @Override
    public List<ActorTrustScoreBase> findAllByLastComputedAtAfter(Instant since) {
        return em.createNamedQuery("ActorTrustScore.findAllByLastComputedAtAfter", ActorTrustScore.class)
                .setParameter("since", since)
                .getResultList().stream().<ActorTrustScoreBase>map(s -> s).toList();
    }

    @Override
    public List<ActorTrustScoreBase> findCapabilityScoresByActorIds(Collection<String> actorIds, String capabilityTag) {
        if (actorIds.isEmpty()) {
            return List.of();
        }
        return em.createNamedQuery("ActorTrustScore.findCapabilityScoresByActorIds", ActorTrustScore.class)
                .setParameter("actorIds", actorIds)
                .setParameter("scoreType", ScoreType.CAPABILITY)
                .setParameter("capabilityKey", capabilityTag)
                .getResultList().stream().<ActorTrustScoreBase>map(s -> s).toList();
    }
}
