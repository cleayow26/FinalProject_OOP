# NEON PULSE API

Base URL: `http://localhost:8080`

The API stores game runs under a display name that the client sends. All endpoints are public. A level is a named game course. The backend seeds one level, `neon-pulse-level-1`.

## Health

`GET /actuator/health`

Returns `200` with `{"status":"UP"}` when the backend is ready.

## Submit a run

`POST /api/runs`

Send a JSON body:

```json
{
  "displayName": "NeonRunner",
  "clientRunId": "run-0001",
  "level": "neon-pulse-level-1",
  "perfect": 3,
  "good": 2,
  "miss": 1,
  "durationMs": 60000,
  "completed": true
}
```

| Field | Type | Rule |
|---|---|---|
| `displayName` | string | Required. Not blank. At most 32 characters. |
| `clientRunId` | string | Required. Not blank. At most 100 characters. |
| `level` | string | Optional. At most 100 characters. A missing or blank value uses `neon-pulse-level-1`. |
| `perfect` | integer | 0 to 10000. |
| `good` | integer | 0 to 10000. |
| `miss` | integer | 0 to 10000. |
| `durationMs` | integer | 1 to 3600000. |
| `completed` | boolean | `true` when the player finishes the level. |

Returns `201` with the stored run:

```json
{
  "id": 1,
  "displayName": "NeonRunner",
  "clientRunId": "run-0001",
  "level": "neon-pulse-level-1",
  "perfect": 3,
  "good": 2,
  "miss": 1,
  "durationMs": 60000,
  "completed": true,
  "score": 900,
  "submittedAt": "2026-11-16T12:00:00Z"
}
```

`submittedAt` is a UTC instant.

The pair `displayName` and `clientRunId` identifies one run. If the pair already exists, the backend returns `200` with the stored run and inserts no row. It ignores the other fields on a replay, even a changed `level` or changed counts. Use a fresh `clientRunId` for each new attempt. Two different display names can use the same `clientRunId`.

## List runs

`GET /api/runs`

Returns `200` with all stored runs. The newest run comes first. Each item has the same fields as the `POST /api/runs` response.

## Leaderboard

`GET /api/leaderboard?limit=10`

Returns `200` with runs ranked by score, highest first. `limit` defaults to 10. The value must be from 1 to 100. Equal scores share a rank. `submittedAt` orders rows with the same rank. One display name can hold several slots.

```json
[
  {"rank": 1, "displayName": "NeonRunner", "score": 900, "submittedAt": "2026-11-16T12:00:00Z"},
  {"rank": 2, "displayName": "PixelFan", "score": 750, "submittedAt": "2026-11-16T12:05:00Z"}
]
```

## Scoring

`score = perfect * 100 + good * 50 + (completed ? 500 : 0)`

`miss` and `durationMs` are stored. They do not change the score.

## Errors

All errors use this shape:

```json
{
  "timestamp": "2026-11-16T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {"displayName": "must not be blank"}
}
```

`fieldErrors` is absent when it has no entries.

| Status | Cause |
|---|---|
| `400` | Invalid body, invalid field value, or invalid `limit`. |
| `404` | Unknown `level` or unknown path. |
| `409` | A duplicate run key reaches the database. |
| `405` | Wrong HTTP method. |
| `415` | Wrong content type. Send `application/json`. |
| `500` | Unexpected server error. |

The desktop app stores scores locally in SQLite on this device and does not call the backend score API. `NEONPULSE_DATA_DIR` selects the local data directory.
