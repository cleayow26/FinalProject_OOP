package com.neonpulse.backend.run;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest
class RunIntegrationTest {

    private static final String VALID_RUN_BODY = "{\"displayName\":\"run_player\",\"clientRunId\":\"run-e2e\","
            + "\"level\":\"neon-pulse-level-1\",\"perfect\":3,\"good\":2,\"miss\":1,\"durationMs\":60000,"
            + "\"completed\":true}";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        jdbcTemplate.update("TRUNCATE runs RESTART IDENTITY CASCADE");
    }

    @Test
    void submitRunReturnsCreatedWithComputedScore() throws Exception {
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_RUN_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("run_player"))
                .andExpect(jsonPath("$.clientRunId").value("run-e2e"))
                .andExpect(jsonPath("$.level").value("neon-pulse-level-1"))
                .andExpect(jsonPath("$.score").value(900));
    }

    @Test
    void replayedRunReturnsOriginalResultWithoutInserting() throws Exception {
        MvcResult first = mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_RUN_BODY))
                .andExpect(status().isCreated())
                .andReturn();
        long firstId = objectMapper
                .readTree(first.getResponse().getContentAsString())
                .get("id")
                .asLong();
        Long countBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM runs", Long.class);

        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_RUN_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.displayName").value("run_player"))
                .andExpect(jsonPath("$.score").value(900));

        Long countAfter = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM runs", Long.class);
        assertThat(countAfter).isEqualTo(countBefore);
    }

    @Test
    void runsListReturnsTheSubmittedRun() throws Exception {
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_RUN_BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].displayName").value("run_player"))
                .andExpect(jsonPath("$[0].clientRunId").value("run-e2e"))
                .andExpect(jsonPath("$[0].score").value(900))
                .andExpect(jsonPath("$[0].level").value("neon-pulse-level-1"));
    }

    @Test
    void leaderboardRanksTheOnlyPlayerFirst() throws Exception {
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_RUN_BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].displayName").value("run_player"))
                .andExpect(jsonPath("$[0].score").value(900));
    }

    @Test
    void leaderboardReordersByScore() throws Exception {
        String lowBody = "{\"displayName\":\"low_player\",\"clientRunId\":\"run-e2e\","
                + "\"level\":\"neon-pulse-level-1\",\"perfect\":3,\"good\":2,\"miss\":1,"
                + "\"durationMs\":60000,\"completed\":true}";
        String highBody = "{\"displayName\":\"high_player\",\"clientRunId\":\"run-high\","
                + "\"perfect\":10,\"good\":0,\"miss\":0,\"durationMs\":30000,\"completed\":true}";
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(lowBody))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(highBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].displayName").value("high_player"))
                .andExpect(jsonPath("$[0].score").value(1500))
                .andExpect(jsonPath("$[1].rank").value(2))
                .andExpect(jsonPath("$[1].displayName").value("low_player"))
                .andExpect(jsonPath("$[1].score").value(900));

        mockMvc.perform(get("/api/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].displayName").value("low_player"))
                .andExpect(jsonPath("$[1].clientRunId").value("run-e2e"))
                .andExpect(jsonPath("$[1].level").value("neon-pulse-level-1"))
                .andExpect(jsonPath("$[1].perfect").value(3))
                .andExpect(jsonPath("$[1].good").value(2))
                .andExpect(jsonPath("$[1].miss").value(1))
                .andExpect(jsonPath("$[1].durationMs").value(60000))
                .andExpect(jsonPath("$[1].completed").value(true))
                .andExpect(jsonPath("$[1].score").value(900));
    }

    @Test
    void submitWithNegativePerfectReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"invalid_player\",\"clientRunId\":\"run-negative\","
                                + "\"perfect\":-1,\"good\":0,\"miss\":0,\"durationMs\":1000,"
                                + "\"completed\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.perfect").exists());
    }

    @Test
    void runsReturnsNewestSubmissionFirst() throws Exception {
        String first = "{\"displayName\":\"order_player\",\"clientRunId\":\"run-first\","
                + "\"perfect\":1,\"good\":0,\"miss\":0,\"durationMs\":1000,\"completed\":false}";
        String second = "{\"displayName\":\"order_player\",\"clientRunId\":\"run-second\","
                + "\"perfect\":2,\"good\":0,\"miss\":0,\"durationMs\":2000,\"completed\":false}";
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(second))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].clientRunId").value("run-second"))
                .andExpect(jsonPath("$[1].clientRunId").value("run-first"));
    }

    @Test
    void sameClientRunIdIsScopedPerDisplayName() throws Exception {
        String firstBody = "{\"displayName\":\"scope_a_player\",\"clientRunId\":\"shared-run-id\","
                + "\"perfect\":2,\"good\":0,\"miss\":0,\"durationMs\":1000,\"completed\":false}";
        String secondBody = "{\"displayName\":\"scope_b_player\",\"clientRunId\":\"shared-run-id\","
                + "\"perfect\":2,\"good\":0,\"miss\":0,\"durationMs\":1000,\"completed\":false}";

        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstBody))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/runs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].displayName").value("scope_b_player"))
                .andExpect(jsonPath("$[0].clientRunId").value("shared-run-id"))
                .andExpect(jsonPath("$[1].displayName").value("scope_a_player"))
                .andExpect(jsonPath("$[1].clientRunId").value("shared-run-id"));
        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void equalScoresShareRankOne() throws Exception {
        String first = "{\"displayName\":\"tie_a_player\",\"clientRunId\":\"tie-run-a\","
                + "\"perfect\":3,\"good\":2,\"miss\":1,\"durationMs\":60000,\"completed\":true}";
        String second = "{\"displayName\":\"tie_b_player\",\"clientRunId\":\"tie-run-b\","
                + "\"perfect\":3,\"good\":2,\"miss\":1,\"durationMs\":60000,\"completed\":true}";

        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(first))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(second))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/leaderboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].rank").value(1))
                .andExpect(jsonPath("$[0].score").value(900))
                .andExpect(jsonPath("$[1].rank").value(1))
                .andExpect(jsonPath("$[1].score").value(900));
    }

    @Test
    void replayWithChangedLevelReturnsOriginalResult() throws Exception {
        String initial = "{\"displayName\":\"replay_level_player\",\"clientRunId\":\"run-e2e\","
                + "\"perfect\":3,\"good\":2,\"miss\":1,\"durationMs\":60000,\"completed\":true}";
        String changed = "{\"displayName\":\"replay_level_player\",\"clientRunId\":\"run-e2e\","
                + "\"level\":\"does-not-exist\",\"perfect\":99,\"good\":0,\"miss\":0,"
                + "\"durationMs\":1000,\"completed\":false}";
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(initial))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changed))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.level").value("neon-pulse-level-1"))
                .andExpect(jsonPath("$.perfect").value(3))
                .andExpect(jsonPath("$.score").value(900));
    }

    @Test
    void submitWithOverLimitPerfectReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"bound_player\",\"clientRunId\":\"run-over\","
                                + "\"perfect\":10001,\"good\":0,\"miss\":0,\"durationMs\":1000,"
                                + "\"completed\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.perfect").exists());
    }

    @Test
    void leaderboardRejectsLimitZero() throws Exception {
        mockMvc.perform(get("/api/leaderboard?limit=0")).andExpect(status().isBadRequest());
    }

    @Test
    void leaderboardRejectsLimitAboveHundred() throws Exception {
        mockMvc.perform(get("/api/leaderboard?limit=101")).andExpect(status().isBadRequest());
    }

    @Test
    void leaderboardRejectsNonNumericLimit() throws Exception {
        mockMvc.perform(get("/api/leaderboard?limit=abc")).andExpect(status().isBadRequest());
    }

    @Test
    void submitWithUnknownLevelReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/runs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"level_player\",\"clientRunId\":\"run-unknown\","
                                + "\"level\":\"does-not-exist\",\"perfect\":1,\"good\":0,\"miss\":0,"
                                + "\"durationMs\":1000,\"completed\":true}"))
                .andExpect(status().isNotFound());
    }
}
