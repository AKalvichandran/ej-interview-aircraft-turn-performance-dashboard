# Candidate backend (Java + Spring Boot)

Java 21 + Spring Boot 4 backend for the aircraft turn performance API.

| | |
|--|--|
| **Repo (solution branch)** | https://github.com/AKalvichandran/ej-interview-aircraft-turn-performance-dashboard/tree/feat/turn-performance-backend |
| Design doc | [`TECH_DESIGN.md`](TECH_DESIGN.md) |
| API contract | [`../docs/api-contract.md`](../docs/api-contract.md) |

---

## Quickstart

**Prerequisites:** JDK 21+, Maven 3.9+, Node.js 22+

### Backend

From the `backend/` directory (so default `../data/...` paths resolve):

```bash
cd backend
mvn spring-boot:run
```

| | URL |
|--|-----|
| API | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |

### Frontend (real API, not mocks)

From the repo root:

```bash
cp .env.example .env.local
```

```dotenv
VITE_USE_MOCK_API=false
VITE_API_BASE_URL=http://localhost:8080
```

```bash
npm install
npm run dev
```

Open the Vite URL. Demo mode must be **off** so the UI calls this backend.

### Tests

```bash
cd backend
mvn test
```

---

## Architecture

Files are loaded once at startup; APIs only query and aggregate.

```text
React UI  --HTTP-->  AirportController
                         |
                    TurnQueryService / SlaService
                         |
              validate → repository (in-memory) → aggregate → DTO
                         ^
              startup: parse JSON/MD → reconstruct turns → cache
```

```text
┌─────────────────────┐     HTTP JSON      ┌──────────────────────────────┐
│  React dashboard    │ ─────────────────► │  Spring Boot API             │
│  (supplied)         │                    │  /api/airports/...           │
└─────────────────────┘                    └──────────────┬───────────────┘
                                                          │
                       ┌──────────────────────────────────┼────────────────┐
                       │                                  ▼                │
                       │  service/   query · aggregate · reconstruct       │
                       │             calculate · map to DTOs               │
                       │                                  │                │
                       │                                  ▼                │
                       │  repository/  in-memory (loaded once at startup)  │
                       │                                  ▲                │
                       │  parser/  turn-events.json + airport-slas.md      │
                       │  domain/  POJOs only                              │
                       └───────────────────────────────────────────────────┘
```

**Performance request path:**

```text
Controller → TurnQueryService → validate dates
           → TurnRepository (cached turns)
           → PerformanceAggregator (KPIs)
           → PerformanceMapper → JSON DTO
```

Sequence diagrams for all three endpoints: [`TECH_DESIGN.md`](TECH_DESIGN.md).

---

## Design notes — what I chose, and why

| What | Why |
|------|-----|
| **Java 21 + Spring Boot 4** | Greenfield; current LTS + latest Boot |
| **In-memory repos** | Fixed dataset; no DB needed for the exercise |
| **Reconstruct turns at startup** | Pay parse cost once; keep the request path simple |
| **Shared `PerformanceAggregator`** | Same KPIs for list + detail; DRY |
| **Thin controller + `GlobalExceptionHandler`** | HTTP mapping separate from business rules |
| **Inclusive `LocalDate` range on arrival date** | Matches the contract; empty ranges return `200` with empty collections / zeros |
| **Unit + MockMvc + fixture ITs** | Cover math, HTTP contract, and end-to-end |

Principles: SRP, DRY, interfaces only when useful, max 4 service deps / method params, meaningful names. More detail in [`TECH_DESIGN.md`](TECH_DESIGN.md).

---

## What I’d improve with more time

- Persist turns / real event stream instead of file + memory
- Repository interfaces when a second implementation appears
- Pagination on detail `turns[]`
- CI (build + test)
- Metrics around reconstruction and queries
- Generalise date type-mismatch errors if more typed params are added

---

## High-level API

Base path: `/api/airports`  
Performance date filters use inclusive local dates (`YYYY-MM-DD`) on the turn’s arrival date.

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/airports/slas` | All airport SLA targets |
| `GET` | `/api/airports/performance?from=&to=` | Turn performance summary per airport in range |
| `GET` | `/api/airports/{airportCode}/performance?from=&to=` | Single-airport summary plus turn/operation detail |

Error body shape (all non-2xx responses):

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "...",
  "path": "/api/airports/performance"
}
```

---

### `GET /api/airports/slas`

**Request**

```http
GET /api/airports/slas
```

```bash
curl http://localhost:8080/api/airports/slas
```

**Responses**

`200 OK` — all configured SLAs:

```json
[
  { "airportCode": "LGW", "targetTurnMinutes": 40 },
  { "airportCode": "LTN", "targetTurnMinutes": 35 }
]
```

---

### `GET /api/airports/performance?from=&to=`

**Request**

| Param | Required | Format | Notes |
|-------|----------|--------|-------|
| `from` | yes | `YYYY-MM-DD` | Inclusive start (arrival date) |
| `to` | yes | `YYYY-MM-DD` | Inclusive end (arrival date) |

```http
GET /api/airports/performance?from=2026-08-03&to=2026-08-09
```

```bash
curl "http://localhost:8080/api/airports/performance?from=2026-08-03&to=2026-08-09"
```

**Responses**

`200 OK` — airports with turns in range:

```json
{
  "from": "2026-08-03",
  "to": "2026-08-09",
  "airports": [
    {
      "airportCode": "LGW",
      "turnCount": 28,
      "averageTurnMinutes": 35.4,
      "turnsMeetingSla": 24,
      "turnsMissingSla": 4,
      "slaCompliancePercentage": 85.7,
      "dailyPerformance": [
        {
          "date": "2026-08-03",
          "turnCount": 4,
          "averageTurnMinutes": 36.5,
          "slaCompliancePercentage": 75.0
        }
      ]
    }
  ]
}
```

`200 OK` — valid range with no turns:

```json
{
  "from": "2026-01-01",
  "to": "2026-01-02",
  "airports": []
}
```

`400 Bad Request` — missing query param:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Required request parameter 'from' for method parameter type LocalDate is not present",
  "path": "/api/airports/performance"
}
```

`400 Bad Request` — invalid date format:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Query parameter 'from' must be a date in YYYY-MM-DD format",
  "path": "/api/airports/performance"
}
```

`400 Bad Request` — `from` after `to`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "'from' must be on or before 'to'",
  "path": "/api/airports/performance"
}
```

---

### `GET /api/airports/{airportCode}/performance?from=&to=`

**Request**

| Param | In | Required | Format | Notes |
|-------|----|----------|--------|-------|
| `airportCode` | path | yes | IATA code | Case-insensitive |
| `from` | query | yes | `YYYY-MM-DD` | Inclusive start (arrival date) |
| `to` | query | yes | `YYYY-MM-DD` | Inclusive end (arrival date) |

```http
GET /api/airports/LGW/performance?from=2026-08-03&to=2026-08-09
```

```bash
curl "http://localhost:8080/api/airports/LGW/performance?from=2026-08-03&to=2026-08-09"
```

**Responses**

`200 OK` — summary plus turns/operations:

```json
{
  "airportCode": "LGW",
  "from": "2026-08-03",
  "to": "2026-08-09",
  "turnCount": 28,
  "averageTurnMinutes": 35.4,
  "turnsMeetingSla": 24,
  "turnsMissingSla": 4,
  "slaCompliancePercentage": 85.7,
  "dailyPerformance": [
    {
      "date": "2026-08-03",
      "turnCount": 4,
      "averageTurnMinutes": 36.5,
      "slaCompliancePercentage": 75.0
    }
  ],
  "turns": [
    {
      "flightNumber": "EZY8101",
      "arrivalDateTime": "2026-08-03T06:02:00",
      "departureDateTime": "2026-08-03T06:36:00",
      "totalTurnMinutes": 34,
      "slaTargetMinutes": 40,
      "metSla": true,
      "operations": [
        {
          "eventType": "aircraftUnloading",
          "startedAt": "2026-08-03T06:04:00",
          "completedAt": "2026-08-03T06:10:00",
          "durationMinutes": 6
        },
        {
          "eventType": "aircraftCleaning",
          "startedAt": "2026-08-03T06:11:00",
          "completedAt": "2026-08-03T06:15:00",
          "durationMinutes": 4
        },
        {
          "eventType": "aircraftLoading",
          "startedAt": "2026-08-03T06:16:00",
          "completedAt": "2026-08-03T06:26:00",
          "durationMinutes": 10
        },
        {
          "eventType": "departurePreparation",
          "startedAt": "2026-08-03T06:27:00",
          "completedAt": "2026-08-03T06:31:00",
          "durationMinutes": 4
        }
      ]
    }
  ]
}
```

`200 OK` — known airport, no turns in range:

```json
{
  "airportCode": "LGW",
  "from": "2026-01-01",
  "to": "2026-01-02",
  "turnCount": 0,
  "averageTurnMinutes": 0.0,
  "turnsMeetingSla": 0,
  "turnsMissingSla": 0,
  "slaCompliancePercentage": 0.0,
  "dailyPerformance": [],
  "turns": []
}
```

`400 Bad Request` — missing query param:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Required request parameter 'from' for method parameter type LocalDate is not present",
  "path": "/api/airports/LGW/performance"
}
```

`400 Bad Request` — invalid date format:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Query parameter 'from' must be a date in YYYY-MM-DD format",
  "path": "/api/airports/LGW/performance"
}
```

`400 Bad Request` — `from` after `to`:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "'from' must be on or before 'to'",
  "path": "/api/airports/LGW/performance"
}
```

`404 Not Found` — unknown airport:

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Unknown airport code: XXX",
  "path": "/api/airports/XXX/performance"
}
```

---

CORS allows the Vite frontend origin (`http://localhost:5173`).
