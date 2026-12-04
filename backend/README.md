# Backend

Spring Boot 4.1 backend for NEON PULSE. PostgreSQL with Flyway migrations, JdbcTemplate for data access.

Run the commands below from `backend/`.

## Setup

1. Copy `.env.example` to `.env` and replace the placeholder values for `DB_USER`, `DB_PASSWORD`, and `DB_NAME`.
2. Run `docker compose up --build`.
3. The API listens on `http://localhost:8080`; health is at `/actuator/health`.

## Score endpoints

Clients send runs with a display name. Each run also carries a client run id. A repeated pair returns the stored result.

- `POST /api/runs` stores a run and returns its score.
- `GET /api/runs` lists all runs, newest first.
- `GET /api/leaderboard?limit=10` ranks runs by score.

## Tests

Run `./gradlew test`.

Testcontainers requires a running Docker daemon.

The endpoint contract is in [API.md](../docs/API.md).
