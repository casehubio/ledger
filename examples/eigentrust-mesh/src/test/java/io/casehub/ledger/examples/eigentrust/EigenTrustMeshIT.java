package io.casehub.ledger.examples.eigentrust;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.inject.Inject;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.casehub.ledger.api.model.ActorTrustScoreBase;
import io.casehub.ledger.api.spi.ActorTrustScoreRepository;
import io.casehub.ledger.runtime.service.TrustScoreJob;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class EigenTrustMeshIT {

    @Inject
    MeshTrustService meshTrustService;

    @Inject
    ActorTrustScoreRepository trustRepo;

    @Inject
    TrustScoreJob trustScoreJob;

    @BeforeEach
    void seedAndCompute() {
        final var entries = meshTrustService.seedEntries();
        meshTrustService.seedAttestations(entries);
        trustScoreJob.runComputation();
    }

    // ── Happy path: agents have different trustScores after attestations ───────

    @Test
    void agentA_hasTrustScoreHigherThanAgentC() {
        final Optional<ActorTrustScoreBase> scoreA = trustRepo.findByActorId(MeshTrustService.AGENT_A);
        final Optional<ActorTrustScoreBase> scoreC = trustRepo.findByActorId(MeshTrustService.AGENT_C);

        assertThat(scoreA).as("agent-a must have a computed trust score").isPresent();
        assertThat(scoreC).as("agent-c must have a computed trust score").isPresent();

        assertThat(scoreA.get().trustScore)
                .as("reliable agent-a should have higher trustScore than unreliable agent-c")
                .isGreaterThan(scoreC.get().trustScore);
    }

    // ── Trust ordering: EigenTrust-informed prior preserves ordering ──────────

    @Test
    void trustOrdering_reliableAgentRanksAboveUnreliable() {
        final Optional<ActorTrustScoreBase> scoreA = trustRepo.findByActorId(MeshTrustService.AGENT_A);
        final Optional<ActorTrustScoreBase> scoreC = trustRepo.findByActorId(MeshTrustService.AGENT_C);

        assertThat(scoreA).isPresent();
        assertThat(scoreC).isPresent();

        assertThat(scoreA.get().trustScore)
                .as("agent-a should rank higher than agent-c under EigenTrust-informed scoring")
                .isGreaterThan(scoreC.get().trustScore);
    }

    // ── Reliable agent has strong direct score ───────────────────────────────

    @Test
    void reliableAgent_hasDirectScoreAboveHalf() {
        final Optional<ActorTrustScoreBase> scoreA = trustRepo.findByActorId(MeshTrustService.AGENT_A);

        assertThat(scoreA).as("agent-a must have a computed trust score").isPresent();

        assertThat(scoreA.get().trustScore)
                .as("reliable agent-a should have a direct trustScore above 0.5")
                .isGreaterThan(0.5);
    }

    // ── REST endpoint returns scores ──────────────────────────────────────────

    @Test
    void restEndpoint_returnsScoresWithTrustFields() {
        given()
                .when().get("/mesh/scores")
                .then()
                .statusCode(200)
                .body("$", org.hamcrest.Matchers.not(org.hamcrest.Matchers.empty()))
                .body("actorId", org.hamcrest.Matchers.hasItem(MeshTrustService.AGENT_A))
                .body("actorId", org.hamcrest.Matchers.hasItem(MeshTrustService.AGENT_B))
                .body("actorId", org.hamcrest.Matchers.hasItem(MeshTrustService.AGENT_C))
                .body("[0].trustScore", org.hamcrest.Matchers.notNullValue());
    }

    // ── Happy path: REST response contains required score fields ──────────────

    @Test
    void meshScores_restEndpoint_returnsTrustScoreField() {
        final io.restassured.response.Response response = given()
                                                                  .when().get("/mesh/scores")
                                                                  .then()
                                                                  .statusCode(200)
                                                                  .extract().response();

        final List<Object> trustScores = response.jsonPath().getList("trustScore");

        assertThat(trustScores)
                .as("every score entry must have a non-null trustScore field")
                .isNotEmpty()
                .doesNotContainNull();
    }

    // ── Happy path: REST response covers all three agent IDs ─────────────────

    @Test
    void meshScores_actorIds_includeAllThreeAgents() {
        final List<String> actorIds = given()
                                              .when().get("/mesh/scores")
                                              .then()
                                              .statusCode(200)
                                              .extract().jsonPath().getList("actorId", String.class);

        assertThat(actorIds)
                .as("score list must contain entries for all three mesh agents")
                .contains(MeshTrustService.AGENT_A, MeshTrustService.AGENT_B, MeshTrustService.AGENT_C);
    }

    // ── Robustness: GET /mesh/scores always returns 200 ──────────────────────

    @Test
    void meshScores_alwaysReturns200() {
        given()
                .when().get("/mesh/scores")
                .then()
                .statusCode(200);

        final List<Object> body = given()
                                          .when().get("/mesh/scores")
                                          .then()
                                          .statusCode(200)
                                          .extract().jsonPath().getList("$");

        assertThat(body).as("GET /mesh/scores must return a valid JSON array, never null").isNotNull();
    }
}
