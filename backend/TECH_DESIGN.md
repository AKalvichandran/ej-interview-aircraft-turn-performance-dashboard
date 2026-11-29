# Technical Design

Java + Spring Boot backend for aircraft turn performance.

This document is the blueprint for implementation. Source code must follow this design.  
Companion doc: [`REQUIREMENTS.md`](REQUIREMENTS.md).

---

## 1. Design principles

| Principle | How we apply it |
|-----------|-----------------|
| **SRP** (Single Responsibility) | Each class has one reason to change. Controllers do not calculate; parsers do not aggregate; services do not know HTTP status codes. |
| **DRY** (Don't Repeat Yourself) | Shared calculation and aggregation live in one place (domain/service helpers). Controllers and DTOs do not reimplement the same math. |
| **Thin controllers** | HTTP mapping + validation only; delegate to application services. |
| **Fail clearly** | Domain/API errors mapped once via a **global exception handler**. |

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
│  GlobalExceptionHandler                                     │
│  dto/ (request/response records)                            │
└────────────────────────────┬────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────┐
│  service/                                                   │
│  SlaService          — expose SLAs                          │
│  TurnQueryService    — date-range queries + API shaping     │
│  PerformanceAggregator — averages, compliance, daily rolls  │
└───────────────┬─────────────────────────────┬───────────────┘
                │                             │
                ▼                             ▼
┌───────────────────────────┐   ┌─────────────────────────────┐
│  domain/                  │   │  repository/                │
│  Turn, Operation, Event…  │   │  AirportSlaRepository       │
│  TurnReconstructor        │   │  TurnRepository             │
│  TurnCalculator           │   │  (file-backed, in-memory)   │
└───────────────────────────┘   └─────────────────────────────┘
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
│   ├── GlobalExceptionHandler
│   ├── dto
│   │   ├── AirportSlaResponse
│   │   ├── NetworkPerformanceResponse
│   │   ├── AirportPerformanceResponse
│   │   ├── DailyPerformanceDto
│   │   ├── TurnDto
│   │   └── OperationDto
│   └── error
│       └── ApiErrorResponse
├── service
│   ├── SlaService
│   ├── TurnQueryService
│   └── PerformanceAggregator
├── domain
│   ├── TurnEvent
│   ├── EventType
│   ├── EventState
│   ├── Operation
│   ├── Turn
│   ├── AirportSla
│   ├── TurnReconstructor
│   └── TurnCalculator
├── repository
│   ├── AirportSlaRepository   — load/find SLAs (file-backed)
│   ├── SlaMarkdownParser      — package-private markdown parse helper
│   ├── TurnRepository         — load/find reconstructed turns (later)
│   └── TurnEventJsonParser    — package-private JSON parse helper (later)
└── config
    ├── CorsConfig
    └── DataPathProperties     — path to ../data (configurable)
```

---

## 4. SRP — class responsibilities

### 4.1 API layer

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `AirportController` | Map 3 HTTP routes; bind path/query params; return DTOs | Parse files, reconstruct turns, compute SLA math |
| `GlobalExceptionHandler` | Translate exceptions → HTTP status + `ApiErrorResponse` | Contain business rules |
| DTO records | Stable JSON shape matching `docs/api-contract.md` | Contain domain logic |

### 4.2 Service layer

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `SlaService` | Expose SLA list for `GET /slas` | Know HTTP |
| `TurnQueryService` | Filter turns by airport + inclusive date range; orchestrate response assembly | Load raw JSON / markdown |
| `PerformanceAggregator` | Compute `turnCount`, averages, SLA counts, %, `dailyPerformance` | Parse events or talk HTTP |

### 4.3 Domain layer

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `TurnReconstructor` | Group events into complete `Turn` aggregates | Aggregate network KPIs |
| `TurnCalculator` | Total minutes, operation durations, `metSla` | Filter by API date range |
| `Turn` / `Operation` / `AirportSla` | Domain model | Depend on Spring Web |

### 4.4 Repository layer (all data access)

| Class | Responsibility | Must not |
|-------|----------------|----------|
| `AirportSlaRepository` | Load SLA file, cache in memory, `getAllAirportSlas` / `findByCode` | Reconstruct turns, know HTTP |
| `SlaMarkdownParser` | Parse markdown table → `AirportSla` list (used only by the repository) | Be called from services/controllers |
| `TurnRepository` | Load/store reconstructed turns; query by airport/date (later) | Aggregate KPIs or serve REST |
| `TurnEventJsonParser` | Deserialize `turn-events.json` (later, package-private) | Reconstruct domain turns |

### 4.5 Config

| Class | Responsibility |
|-------|----------------|
| `CorsConfig` | Allow frontend origin |
| `DataPathProperties` | Configurable paths to data files |
| `DataInitializer` (top-level) | Call `repository.load()` at startup |

---

## 5. DRY — shared logic (do not duplicate)

| Concern | Single owner | Reused by |
|---------|--------------|-----------|
| Minutes between two local datetimes | `TurnCalculator` | Turn total + each operation |
| `metSla` | `TurnCalculator` (or `Turn` factory) | All responses that include turns |
| Average + compliance % + daily buckets | `PerformanceAggregator` | Network endpoint **and** airport detail endpoint |
| Inclusive date-range predicate | `TurnQueryService` (one method) | Both performance endpoints |
| Error JSON body shape | `ApiErrorResponse` + `GlobalExceptionHandler` | All error paths |

**Rule:** If network and airport-detail summaries share fields, build the summary once (e.g. aggregator returns a shared summary model) and map to DTOs — do not copy-paste aggregation in two service methods.

---

## 6. API resources (controller contract)

`AirportController` — `@RequestMapping("/api/airports")`

| Method | Path | Service call |
|--------|------|--------------|
| `GET` | `/slas` | `SlaService.getAll()` |
| `GET` | `/performance` | `TurnQueryService.getNetworkPerformance(from, to)` |
| `GET` | `/{airportCode}/performance` | `TurnQueryService.getAirportPerformance(code, from, to)` |

Stubs exist today; replace `UnsupportedOperationException` with real delegation when implementing.

---

## 7. Global exception handler

`@RestControllerAdvice` class: `GlobalExceptionHandler`

### 7.1 Exception strategy

| Exception | HTTP | When |
|-----------|------|------|
| `InvalidDateRangeException` | 400 | Missing/malformed `from`/`to`, or `from` > `to` |
| `UnknownAirportException` | 404 | `airportCode` not in known SLA set |
| `MethodArgumentTypeMismatchException` / bind errors | 400 | Bad query/path types |
| `MissingServletRequestParameterException` | 400 | Missing required `from`/`to` |
| `Exception` (fallback) | 500 | Unexpected failures |

### 7.2 Error body (stable shape)

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Query parameter 'from' must be a date in YYYY-MM-DD format",
  "path": "/api/airports/performance"
}
```

### 7.3 SRP note

Services/domain throw **domain exceptions** (no `ResponseEntity` in domain).  
Only `GlobalExceptionHandler` decides status codes and error JSON. Controllers stay free of `try/catch` for expected business errors.

---

## 8. Domain flow

```text
Startup (DataInitializer / ApplicationRunner)
  AirportSlaRepository.load()     → parse markdown, cache SLAs
  TurnRepository.load()           → parse events, reconstruct turns, cache (later)

Request
  Controller validates presence of params (Spring) + service parses LocalDate
  TurnQueryService filters TurnRepository by date [from, to] (+ airport if needed)
  PerformanceAggregator builds summary + dailyPerformance
  Map domain → DTOs → JSON
```

### 8.1 Incomplete turns

Document the chosen rule in code comments / README. Default design choice:

- A turn is included only if it has completed `aircraftArrival` **and** completed `aircraftDeparture`.
- Operations missing STARTED or COMPLETED are omitted from `operations[]` (or turn excluded if policy is strict — pick one and test it).

---

## 9. Configuration

`application.properties` (initial):

```properties
server.port=8080
spring.application.name=turn-performance
app.data.events-path=../data/turn-events.json
app.data.slas-path=../data/airport-slas.md
```

CORS: allow `http://localhost:5173` (and optionally `http://localhost:4173`).

---

## 10. Testing strategy (aligned to SRP)

| Layer | What to test | Example |
|-------|--------------|---------|
| Domain | Reconstruction + calculator | Fixture of ~1 turn’s events → minutes, `metSla` |
| Aggregator | Averages, %, daily grouping | Small in-memory turn list |
| Repository | File load + find methods | `AirportSlaRepository` against fixture markdown |
| Service | Inclusive range, unknown airport | `TurnQueryService` with in-memory repository |
| API | Status codes + JSON shape | `@WebMvcTest` + exception handler |
| Slice/IT | Optional: load real data file once | Smoke for `/slas` count = 5 |

Do **not** put calculation assertions only in controller tests — that violates SRP of tests as well as production code.

---

## 11. Implementation order (follow this doc)

1. Domain model + `TurnCalculator` + unit tests  
2. `TurnReconstructor` + unit tests  
3. Repositories (`AirportSlaRepository`, later `TurnRepository`) + `DataInitializer`  
4. `PerformanceAggregator` + `TurnQueryService` / `SlaService`  
5. DTOs + `AirportController` wiring  
6. `GlobalExceptionHandler` + API error tests  
7. `CorsConfig` + manual frontend check (`VITE_USE_MOCK_API=false`)  

---

## 12. Explicit non-goals (keep design small)

- No JPA / database  
- No security layer  
- No OpenAPI generation required (optional later)  
- No changes to the supplied frontend  

---

## 13. Traceability

| Requirement area | Design owner |
|------------------|--------------|
| SLA endpoint | `SlaService` + `AirportSlaRepository` |
| Network / airport performance | `TurnQueryService` + `PerformanceAggregator` + `TurnRepository` |
| Turn + operation durations | `TurnReconstructor` + `TurnCalculator` |
| HTTP errors | `GlobalExceptionHandler` |
| CORS / port | `config` + `application.properties` |
