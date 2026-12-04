package com.neonpulse.client.backend;

import com.neonpulse.client.model.LeaderboardRow;
import com.neonpulse.client.model.PlayerAccount;
import com.neonpulse.client.model.RunResult;
import com.neonpulse.client.model.RunTally;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class SqliteScoreStore implements ScoreGateway {
    private static final int MAX_LEADERBOARD_LIMIT = 100;
    private static final String DEFAULT_LEVEL = "neon-pulse-level-1";
    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS runs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                client_run_id TEXT NOT NULL UNIQUE,
                username TEXT NOT NULL,
                level TEXT NOT NULL,
                perfect INTEGER NOT NULL,
                good INTEGER NOT NULL,
                miss INTEGER NOT NULL,
                duration_ms INTEGER NOT NULL,
                completed INTEGER NOT NULL,
                score INTEGER NOT NULL,
                submitted_at_ms INTEGER NOT NULL
            ) STRICT
            """;
    private static final String CREATE_LEADERBOARD_INDEX = """
            CREATE INDEX IF NOT EXISTS runs_leaderboard
                ON runs (score DESC, submitted_at_ms, client_run_id)
            """;
    private static final String INSERT = """
            INSERT INTO runs (client_run_id, username, level, perfect, good, miss,
                duration_ms, completed, score, submitted_at_ms)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (client_run_id) DO NOTHING
            """;
    private static final String FIND_RUN = """
            SELECT id, client_run_id, level, perfect, good, miss, duration_ms,
                completed, score, submitted_at_ms FROM runs WHERE client_run_id = ?
            """;
    private static final String LEADERBOARD = """
            WITH top_runs AS (
                SELECT username, score, submitted_at_ms, client_run_id
                FROM runs ORDER BY score DESC, submitted_at_ms, client_run_id LIMIT ?
            )
            SELECT RANK() OVER (ORDER BY score DESC) AS rank_value,
                username, score, submitted_at_ms
            FROM top_runs ORDER BY score DESC, submitted_at_ms, client_run_id
            """;

    private final Path databaseFile;
    private final Clock clock;

    public SqliteScoreStore() {
        this(DesktopDataPaths.scoreDatabase());
    }

    public SqliteScoreStore(Path databaseFile) {
        this(databaseFile, Clock.systemUTC());
    }

    public SqliteScoreStore(Path databaseFile, Clock clock) {
        databaseFile = databaseFile.normalize();
        if (!databaseFile.isAbsolute() || databaseFile.getParent() == null) {
            throw new IllegalArgumentException("The score database needs an absolute file path");
        }
        this.databaseFile = databaseFile;
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public RunResult submitRun(PlayerAccount account, RunTally tally) {
        Objects.requireNonNull(account, "An account is required");
        Objects.requireNonNull(tally, "A run is required");
        String username = requireName(account.username());
        String runId = requireRunId(tally.clientRunId());
        String level = tally.level() == null || tally.level().isBlank() ? DEFAULT_LEVEL : tally.level();
        requireCount(tally.perfect(), "perfect");
        requireCount(tally.good(), "good");
        requireCount(tally.miss(), "miss");
        if (tally.durationMs() < 1 || tally.durationMs() > 3_600_000L) {
            throw new IllegalArgumentException("durationMs must be between 1 and 3600000");
        }
        int score = computeScore(tally);

        try {
            Files.createDirectories(databaseFile.getParent());
            try (Connection connection = open(false);
                    Statement schema = connection.createStatement()) {
                schema.executeUpdate(CREATE_TABLE);
                schema.executeUpdate(CREATE_LEADERBOARD_INDEX);
                try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
                    insert.setString(1, runId);
                    insert.setString(2, username);
                    insert.setString(3, level);
                    insert.setInt(4, tally.perfect());
                    insert.setInt(5, tally.good());
                    insert.setInt(6, tally.miss());
                    insert.setLong(7, tally.durationMs());
                    insert.setInt(8, tally.completed() ? 1 : 0);
                    insert.setInt(9, score);
                    insert.setLong(10, clock.millis());
                    insert.executeUpdate();
                }
                return findRun(connection, runId);
            }
        } catch (IOException | SQLException e) {
            throw new BackendException(BackendException.Kind.SERVER,
                    "Could not save the local score. Check that the data directory is writable, then retry.", e);
        }
    }

    @Override
    public List<LeaderboardRow> getLeaderboard(int limit) {
        if (limit < 1 || limit > MAX_LEADERBOARD_LIMIT) {
            throw new IllegalArgumentException("Limit must be between 1 and " + MAX_LEADERBOARD_LIMIT);
        }
        if (Files.notExists(databaseFile)) {
            return List.of();
        }
        List<LeaderboardRow> rows = new ArrayList<>();
        try (Connection connection = open(true);
                PreparedStatement query = connection.prepareStatement(LEADERBOARD)) {
            query.setInt(1, limit);
            try (ResultSet results = query.executeQuery()) {
                while (results.next()) {
                    rows.add(new LeaderboardRow(
                            results.getLong("rank_value"),
                            results.getString("username"),
                            results.getInt("score"),
                            Instant.ofEpochMilli(results.getLong("submitted_at_ms")).toString()));
                }
            }
        } catch (SQLException e) {
            throw new BackendException(BackendException.Kind.SERVER,
                    "Could not read the local leaderboard. Check that the score database is readable, then retry.", e);
        }
        return List.copyOf(rows);
    }

    private Connection open(boolean readOnly) throws SQLException {
        String url = "jdbc:sqlite:" + databaseFile.toUri().toASCIIString();
        return DriverManager.getConnection(url + (readOnly ? "?mode=ro" : ""));
    }

    private static RunResult findRun(Connection connection, String runId) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(FIND_RUN)) {
            query.setString(1, runId);
            try (ResultSet result = query.executeQuery()) {
                if (!result.next()) {
                    throw new SQLException("Saved run was not found");
                }
                return readRun(result);
            }
        }
    }

    private static RunResult readRun(ResultSet result) throws SQLException {
        return new RunResult(
                result.getLong("id"),
                result.getString("client_run_id"),
                result.getString("level"),
                result.getInt("perfect"),
                result.getInt("good"),
                result.getInt("miss"),
                result.getLong("duration_ms"),
                result.getInt("completed") != 0,
                result.getInt("score"),
                Instant.ofEpochMilli(result.getLong("submitted_at_ms")).toString());
    }

    private static int computeScore(RunTally tally) {
        return tally.perfect() * 100 + tally.good() * 50 + (tally.completed() ? 500 : 0);
    }

    private static String requireName(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("A username is required");
        }
        return username;
    }

    private static String requireRunId(String runId) {
        if (runId == null || runId.isBlank() || runId.length() > 100) {
            throw new IllegalArgumentException("A clientRunId of at most 100 characters is required");
        }
        return runId;
    }

    private static void requireCount(int value, String name) {
        if (value < 0 || value > 10000) {
            throw new IllegalArgumentException(name + " must be between 0 and 10000");
        }
    }
}
