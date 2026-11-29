# Project Requirements

Aircraft turn performance backend for the easyJet take-home exercise.

The supplied React frontend is out of scope. This backend must satisfy the API contract so the frontend can run with demo mode disabled.

---

## 1. Goal

Build a Java + Spring Boot backend that:

1. Reads supplied turn event data and airport SLA definitions.
2. Reconstructs aircraft turns and calculates performance.
3. Exposes three HTTP endpoints consumed by the React dashboard.
4. Includes automated tests in a passing state.
5. Runs locally cross-platform with managed dependencies (Maven).

---

## 2. Source data (read-only)

| File | Purpose |
|------|---------|
| `../data/turn-events.json` | Legacy export of turn lifecycle events (JSON array). **Do not modify.** |
| `../data/airport-slas.md` | Per-airport target turn times. |

### 2.1 Event fields

| Field | Description |
|-------|-------------|
| `eventId` | Unique event id |
| `flightNumber` | Identifies a turn within a local calendar day (reused across days) |
| `airportCode` | Three-letter airport code |
| `eventType` | Lifecycle type (see below) |
| `state` | `STARTED` or `COMPLETED` |
| `eventDateTime` | Airport-local ISO-8601 datetime **without** timezone offset |

### 2.2 Event lifecycle (order)

| Order | Event type | Valid states | Role |
|------:|------------|--------------|------|
| 1 | `aircraftArrival` | `COMPLETED` only | Start of turn |
| 2 | `aircraftUnloading` | `STARTED`, `COMPLETED` | Operation with duration |
| 3 | `aircraftCleaning` | `STARTED`, `COMPLETED` | Operation with duration |
| 4 | `aircraftLoading` | `STARTED`, `COMPLETED` | Operation with duration |
| 5 | `departurePreparation` | `STARTED`, `COMPLETED` | Operation with duration |
| 6 | `aircraftDeparture` | `COMPLETED` only | End of turn |

### 2.3 Airports and SLAs

| Airport | Code | Target turn minutes |
|---------|------|--------------------:|
| London Gatwick | `LGW` | 40 |
| London Luton | `LTN` | 35 |
| Manchester | `MAN` | 42 |
| Bristol | `BRS` | 38 |
| Amsterdam Schiphol | `AMS` | 45 |

---

## 3. Functional requirements

### 3.1 Turn reconstruction

- A **turn** starts at completed `aircraftArrival` and ends at completed `aircraftDeparture`.
- A turn belongs to the **local calendar date** of its completed `aircraftArrival`.
- Flight numbers are unique per day, not globally; identity is effectively `(flightNumber, arrivalDate)` (and airport for routing).
- Intermediate operations have duration from `STARTED` → `COMPLETED`.

### 3.2 Calculations

| Metric | Rule |
|--------|------|
| `totalTurnMinutes` | Elapsed minutes from arrival → departure |
| Operation `durationMinutes` | Elapsed minutes from operation STARTED → COMPLETED |
| `metSla` | `true` when `totalTurnMinutes <= slaTargetMinutes` |
| `averageTurnMinutes` | Arithmetic mean of turn totals in the result set |
| `slaCompliancePercentage` | `turnsMeetingSla / turnCount × 100` |
| `dailyPerformance` | Same aggregations grouped by local arrival date |

Integer or decimal numeric values are acceptable to the frontend.

### 3.3 Date range filtering

- `from` and `to` are required query params on performance endpoints.
- Format: `YYYY-MM-DD`.
- Range is **inclusive** on both ends.
- Filter uses the turn’s arrival local date.

### 3.4 Empty results

For a valid date range with no turns: return **HTTP 200** with empty collections and zero counts. Do not invent data.

---

## 4. API requirements

Base URL for local frontend: `http://localhost:8080`  
All JSON field names and enum values are **case-sensitive**.

### 4.1 Retrieve airport SLAs

```http
GET /api/airports/slas
```

Return all five SLA definitions:

```json
[
  { "airportCode": "LGW", "targetTurnMinutes": 40 }
]
```

### 4.2 Network performance

```http
GET /api/airports/performance?from=YYYY-MM-DD&to=YYYY-MM-DD
```

Return performance for each airport that has turns in range, including `dailyPerformance`.

### 4.3 Airport detail performance

```http
GET /api/airports/{airportCode}/performance?from=YYYY-MM-DD&to=YYYY-MM-DD
```

Same summary fields as network view for that airport, plus full `turns[]` with `operations[]`.

Detailed response shapes: `../docs/api-contract.md`.

### 4.4 Errors

| Case | Expected |
|------|----------|
| Missing / invalid `from` or `to` | Conventional 4xx (e.g. 400) |
| Unknown `airportCode` | Conventional 4xx (e.g. 404) |
| Any non-2xx | Treated as failure by the frontend |

CORS must allow the Vite frontend origin (e.g. `http://localhost:5173`) when origins differ.

---

## 5. Non-functional requirements

| Area | Requirement |
|------|-------------|
| Stack | Java 17+, Spring Boot 3.x, Maven |
| Portability | Locally runnable cross-platform |
| Dependencies | Managed via Maven (`pom.xml`) |
| Quality | Clear structure, tests green |
| Data integrity | Do not mutate supplied source files |
| Frontend | Works with `VITE_USE_MOCK_API=false` |

---

## 6. Out of scope

- Redesigning or extending the React frontend
- Authentication / authorization
- Persisting to a database (in-memory from files is sufficient)
- Real-time event streaming (static JSON is the source of truth for this exercise)

---

## 7. Acceptance checklist

- [ ] Frontend retrieves all five SLA definitions from this backend
- [ ] Network performance calculated for an inclusive date range
- [ ] Airport detail contains all turns in range and operation durations
- [ ] Backend automated tests pass
- [ ] Frontend runs against this backend with mock API disabled
- [ ] README / design notes explain choices and tradeoffs
