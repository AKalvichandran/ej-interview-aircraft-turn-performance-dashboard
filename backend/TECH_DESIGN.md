# Technical Design

Java + Spring Boot backend for aircraft turn performance.

This document reflects the current backend structure. Source code should follow this design.

---

## 1. Design principles

| Principle | How we apply it |
|-----------|-----------------|
| **SRP** (Single Responsibility) | Each class has one reason to change. Controllers do not calculate; parsers do not aggregate; services do not know HTTP status codes. |
| **DRY** (Don't Repeat Yourself) | Shared calculation and aggregation live in one place. Controllers and DTOs do not reimplement the same math. |
| **Thin controllers** | HTTP mapping only; delegate to application services. |
| **Domain = models only** | `domain/` holds POJOs / records / enums. No Spring beans or business orchestration there. |
| **Fail clearly** | Domain/API errors mapped once via a **global exception handler**. |
| **Max 4 method params** | Methods take at most four parameters. Prefer a small value type (e.g. `DateRange`) when inputs grow. |
| **Max 4 service dependencies** | **Service** classes inject at most four collaborators. Does **not** apply to domain models or DTOs. |

---

## 2. High-level architecture

```text
┌─────────────────────────────────────────────────────────────┐
│                     React frontend (given)                  │
└────────────────────────────┬────────────────────────────────┘
                             │ HTTP JSON
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  api/                                                       │
│  AirportController                                          │
│  exception/GlobalExceptionHandler                           │
│  dto/ (request/response records)                            │
└────────────────────────────┬────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  service/                                                   │
│  SlaService              — expose SLAs                      │
│  TurnQueryService        — date-range queries + DTO shaping │
│  PerformanceAggregator   — averages, compliance, daily rolls│
│  TurnReconstructor       — events → complete Turn           │
│  TurnCalculator          — minutes between + metSla         │
└───────────────┬─────────────────────────────┬───────────────┘
                │                             │
                ▼                             ▼
┌───────────────────────────┐   ┌─────────────────────────────┐
│  domain/ (POJOs only)     │   │  repository/                │
│  Turn, Operation, Event…  │   │  AirportSlaRepository       │
│  AirportSla, summaries…   │   │  TurnRepository             │
└───────────────────────────┘   │  (file-backed, in-memory)   │
                                └─────────────────────────────┘
```

**In-memory model:** repositories load from `../data/*` at startup, cache in memory, and serve queries. No database for this exercise.

---

## 3. Package layout

```text
com.easyjet.turnperformance
├── TurnPerformanceApplication
├── DataInitializer            — startup load into repositories
├── api
│   ├── AirportController
│   ├── dto
│   │   ├── AirportSlaResponse
│   │   ├── AirportsPerformanceResponse
│   │   ├── AirportSummaryDto
│   │   └── DailyPerformanceDto
│   ├── error
│   │   └── ApiErrorResponse
│   └── exception
│       ├── GlobalExceptionHandler
│       └── InvalidDateRangeException
├── service
│   ├── SlaService
│   ├── TurnQueryService
│   ├── PerformanceAggregator
│   ├── TurnReconstructor
│   ├── TurnCalculator
│   └── mapper
│       ├── AirportSlaMapper
│       └── PerformanceMapper
├── domain                     — models only (no service logic)
│   ├── TurnEvent
│   ├── EventType
│   ├── EventState
│   ├── Operation
│   ├── Turn
│   ├── TurnKey
│   ├── AirportSla
│   ├── AirportPerformanceSummary
│   └── DailyPerformanceSummary
├── repository
│   ├── AirportSlaRepository
│   └── TurnRepository
├── parser
│   ├── SlaMarkdownParser
│   └── TurnEventJsonParser
├── validation
│   └── DateRangeValidator
└── config
    ├── CorsConfig
    └── DataPathProperties
```

---

## 4. SRP — class responsibilities

### 4.1 API layer

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `AirportController` | Map HTTP routes; bind path/query params; return DTOs | Parse files, reconstruct turns, compute SLA math |
| `GlobalExceptionHandler` | Translate exceptions → HTTP status + `ApiErrorResponse` | Contain business rules |
| DTO records | Stable JSON shape matching `docs/api-contract.md` | Contain domain logic |

### 4.2 Service layer

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `SlaService` | Load SLAs and map to DTOs for `GET /slas` | Know HTTP |
| `TurnQueryService` | Inclusive date-range queries; assemble API responses | Load raw JSON / markdown |
| `PerformanceAggregator` | Compute `turnCount`, averages, SLA counts, %, `dailyPerformance` | Parse events or talk HTTP |
| `TurnReconstructor` | Group events into complete `Turn` aggregates | Aggregate network KPIs |
| `TurnCalculator` | Total minutes, operation durations, `metSla` | Filter by API date range |
| `AirportSlaMapper` / `PerformanceMapper` | Domain → API DTO mapping | Contain business rules or talk to repositories |

### 4.3 Domain layer (POJOs only)

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `Turn` / `Operation` / `TurnEvent` / `TurnKey` | Domain model | Contain orchestration or Spring wiring |
| `AirportSla` | Airport SLA target | Depend on Spring Web |
| `AirportPerformanceSummary` / `DailyPerformanceSummary` | Aggregated performance results | Depend on Spring Web / HTTP |
| `EventType` / `EventState` | Lifecycle enums | — |

### 4.4 Repository layer

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `AirportSlaRepository` | Load SLA file, cache in memory, lookup by code | Reconstruct turns, know HTTP |
| `TurnRepository` | Parse events via reconstructor; query by inclusive arrival date | Aggregate KPIs or serve REST |

### 4.5 Parser / validation / config

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `SlaMarkdownParser` | Markdown table → `AirportSla` list | Own application state or serve HTTP |
| `TurnEventJsonParser` | `turn-events.json` → `TurnEvent` list | Reconstruct turns or serve HTTP |
| `DateRangeValidator` | Parse/validate inclusive `from`/`to` | Know repositories or HTTP |
| `CorsConfig` | Allow frontend origin | — |
| `DataPathProperties` | Configurable paths to data files | — |
| `DataInitializer` | Call `repository.load()` at startup | — |

---

## 5. DRY — shared logic (do not duplicate)

| Concern | Single owner | Reused by |
|---------|--------------|-----------|
| Minutes between two local datetimes | `TurnCalculator` | Turn total + each operation |
| `metSla` | `TurnCalculator` | All responses that include turns |
| Average + compliance % + daily buckets | `PerformanceAggregator` | Network endpoint **and** airport detail endpoint |
| Inclusive date-range validation | `DateRangeValidator` | Both performance endpoints |
| Inclusive date-range query | `TurnRepository.findByArrivalDateBetween` | Both performance endpoints |
| Error JSON body shape | `ApiErrorResponse` + `GlobalExceptionHandler` | All error paths |

**Rule:** Network and airport-detail summaries share aggregation via `PerformanceAggregator` — map once to DTOs; do not copy-paste KPI math.

---

## 6. API resources (controller contract)

`AirportController` — `@RequestMapping("/api/airports")`

| Method | Path | Service call | Status |
|--------|------|--------------|--------|
| `GET` | `/slas` | `SlaService.getAllAirportSlas()` | Implemented |
| `GET` | `/performance` | `TurnQueryService.getAirportsPerformance(from, to)` | Implemented |
| `GET` | `/{airportCode}/performance` | `TurnQueryService.getAirportPerformance(code, from, to)` | Stub (`501`) |

Date range rules:

- `from` and `to` required, `YYYY-MM-DD`
- Inclusive on both ends
- Filter on turn arrival local date
- Valid range with no turns → HTTP `200` with empty collections / zeros

---

## 7. Global exception handler

`@RestControllerAdvice` in `api.exception.GlobalExceptionHandler`

| Exception | HTTP | When |
|-----------|------|------|
| `InvalidDateRangeException` | 400 | Malformed `from`/`to`, or `from` > `to` |
| `MissingServletRequestParameterException` | 400 | Missing required `from`/`to` |
| `UnsupportedOperationException` | 501 | Stub airport-detail endpoint |
| `UnknownAirportException` (planned) | 404 | `airportCode` not in known SLA set |
| `Exception` (fallback) | 500 | Unexpected failures |

Error body:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Query parameter 'from' must be a date in YYYY-MM-DD format",
  "path": "/api/airports/performance"
}
```

Services throw domain/API exceptions; only the handler maps them to status codes. Controllers stay free of `try/catch` for expected errors.

---

## 8. Domain flow

```text
Startup (DataInitializer)
  AirportSlaRepository.load()  → parse markdown, cache SLAs
  TurnRepository.load()        → parse events, reconstruct turns, cache

Request (airports performance)
  DateRangeValidator validates from/to
  TurnRepository.findByArrivalDateBetween(from, to)
  PerformanceAggregator.summarizeByAirport(turns)
  TurnQueryService maps summaries → AirportsPerformanceResponse
```

### Incomplete turns

- A turn is included only if it has completed `aircraftArrival` **and** completed `aircraftDeparture`.
- Operations missing STARTED or COMPLETED are omitted from that turn’s `operations` list.

---

## 9. Configuration

`application.properties`:

```properties
server.port=8080
spring.application.name=turn-performance
app.data.events-path=../data/turn-events.json
app.data.slas-path=../data/airport-slas.md
```

CORS: allow `http://localhost:5173` (and optionally `http://localhost:4173`).

---

## 10. Testing strategy

| Layer | What to test | Example |
|-------|--------------|---------|
| Service (reconstructor) | Events → turn minutes / `metSla` / operations | Fixture of one turn’s events |
| Aggregator | Averages, %, daily grouping | Small in-memory turn list |
| Repository | File load + find methods | `AirportSlaRepository` against fixture markdown |
| Service (query) | Inclusive range orchestration | `TurnQueryService` with stubs/fixtures |
| Validation | Bad / inverted dates | `DateRangeValidator` |
| API | Status codes + DTO body | MockMvc integration tests |

Do **not** put calculation assertions only in controller tests.

---

## 11. Implementation status

1. Domain models — done  
2. `TurnCalculator` + `TurnReconstructor` — done  
3. Repositories + `DataInitializer` — done  
4. `PerformanceAggregator` + `SlaService` + network `TurnQueryService` — done  
5. SLA + network DTOs / controller wiring — done  
6. `GlobalExceptionHandler` + date validation — done  
7. CORS — done  
8. Airport-detail endpoint (`/{airportCode}/performance`) — **remaining**

---

## 12. Explicit non-goals

- No JPA / database  
- No security layer  
- No OpenAPI generation required  
- No changes to the supplied frontend  

---

## 13. Traceability

| Area | Owner |
|------|-------|
| SLA endpoint | `SlaService` + `AirportSlaRepository` |
| Network / airport performance | `TurnQueryService` + `PerformanceAggregator` + `TurnRepository` |
| Turn + operation durations | `TurnReconstructor` + `TurnCalculator` |
| HTTP errors | `GlobalExceptionHandler` |
| CORS / port | `config` + `application.properties` |
