# Technical Design

Java 21 + Spring Boot 4 backend for aircraft turn performance.

---

## Design principles

| Principle | Practice |
|-----------|----------|
| **SRP** | One reason to change per class. Controllers map HTTP only; services hold logic; parsers only parse. |
| **DRY** | Shared calculation lives in one place (`TurnCalculator`, `PerformanceAggregator`). No copied KPI math. |
| **Interfaces where useful** | Introduce an interface when there are (or will be) multiple implementations, or when tests need a clear seam. Prefer a concrete class when there is only one implementation and no mocking benefit. |
| **Depend on abstractions at boundaries** | Controllers depend on services; services depend on repositories/parsers — not on file formats or HTTP types. |
| **Domain = models only** | `domain/` holds POJOs / records / enums. No Spring beans or orchestration. |
| **Meaningful names** | Name by role (`TurnQueryService`, `DateRangeValidator`), not by layer jargon alone. |
| **Small surface area** | Max 4 method parameters; max 4 injected dependencies on services. Prefer a small value type when inputs grow. |
| **Fail clearly** | Throw typed exceptions; map once in `GlobalExceptionHandler`. Controllers stay free of `try/catch` for expected errors. |
| **Thin controllers** | Bind params, call a service, return DTOs. |

---

## Architecture

```text
React frontend
      │ HTTP JSON
      ▼
api/  (AirportController, DTOs, GlobalExceptionHandler)
      ▼
service/  (query, aggregate, reconstruct, calculate, map to DTOs)
      ▼
repository/  (in-memory, loaded from files at startup)
      ▲
domain/  (POJOs only)    parser/  (markdown + JSON)
```

Data is loaded once at startup into in-memory repositories. No database for this exercise.

---

## Package layout

```text
com.easyjet.turnperformance
├── api/          controller, DTOs, errors, exception handler
├── service/      business logic + mappers
├── domain/       models only
├── repository/   in-memory data access
├── parser/       file → domain
├── validation/   date-range rules
└── config/       CORS, data paths, OpenAPI
```

---

## API

Base path: `/api/airports`

| Method | Path | Notes |
|--------|------|--------|
| `GET` | `/slas` | All airport SLA targets |
| `GET` | `/performance?from=&to=` | Summary per airport (inclusive arrival dates) |
| `GET` | `/{airportCode}/performance?from=&to=` | One airport + turn/operation detail |

`from` / `to` are required `YYYY-MM-DD`. Empty ranges return `200` with empty collections / zeros.

Errors (`ApiErrorResponse`): invalid dates → `400`; unknown airport → `404`; unexpected → `500`.

### Sequence: `GET /api/airports/slas`

```mermaid
sequenceDiagram
    participant Client
    participant Controller as AirportController
    participant SlaService
    participant SlaRepo as AirportSlaRepository
    participant Mapper as AirportSlaMapper

    Client->>Controller: GET /api/airports/slas
    Controller->>SlaService: getAllAirportSlas()
    SlaService->>SlaRepo: getAllAirportSlas()
    SlaRepo-->>SlaService: List AirportSla
    SlaService->>Mapper: toResponseList(slas)
    Mapper-->>SlaService: List AirportSlaResponse
    SlaService-->>Controller: responses
    Controller-->>Client: 200 JSON
```

### Sequence: `GET /api/airports/performance`

```mermaid
sequenceDiagram
    participant Client
    participant Controller as AirportController
    participant Query as TurnQueryService
    participant Validator as DateRangeValidator
    participant TurnRepo as TurnRepository
    participant Aggregator as PerformanceAggregator
    participant Mapper as PerformanceMapper

    Client->>Controller: GET /performance?from&to
    Controller->>Query: getAirportListPerformance(from, to)
    Query->>Validator: validateInclusiveRange(from, to)
    Validator-->>Query: ok
    Query->>TurnRepo: findByArrivalDateBetween(from, to)
    TurnRepo-->>Query: List Turn
    Query->>Aggregator: summarizeByAirport(turns)
    Aggregator-->>Query: List AirportPerformanceSummary
    Query->>Mapper: toAirportListPerformanceResponse(...)
    Mapper-->>Query: AirportListPerformanceResponse
    Query-->>Controller: response
    Controller-->>Client: 200 JSON
```

### Sequence: `GET /api/airports/{airportCode}/performance`

```mermaid
sequenceDiagram
    participant Client
    participant Controller as AirportController
    participant Query as TurnQueryService
    participant Validator as DateRangeValidator
    participant TurnRepo as TurnRepository
    participant Aggregator as PerformanceAggregator
    participant Mapper as PerformanceMapper

    Client->>Controller: GET /{code}/performance?from&to
    Controller->>Query: getAirportDetailPerformance(code, from, to)
    Query->>Validator: validateInclusiveRange(from, to)
    Validator-->>Query: ok
    Query->>TurnRepo: isKnownAirport(code)
    alt unknown airport
        TurnRepo-->>Query: false
        Query-->>Controller: UnknownAirportException
        Controller-->>Client: 404
    else known airport
        TurnRepo-->>Query: true
        Query->>TurnRepo: findByAirportCodeAndArrivalDateBetween(...)
        TurnRepo-->>Query: List Turn
        Query->>Aggregator: summarizeAirport(code, turns)
        Aggregator-->>Query: AirportPerformanceSummary
        Query->>Mapper: toAirportDetailPerformanceResponse(...)
        Mapper-->>Query: AirportDetailPerformanceResponse
        Query-->>Controller: response
        Controller-->>Client: 200 JSON
    end
```

---

## Domain flow

```text
Startup
  load SLAs + events → reconstruct complete turns → cache

Performance request
  validate date range → query turns → aggregate KPIs → map to DTOs
```

A turn is included only when both completed `aircraftArrival` and completed `aircraftDeparture` exist. Incomplete operations are omitted from that turn.

---

## Testing

| Layer | Focus |
|-------|--------|
| Unit | Calculator, reconstructor, aggregator, mapper, validator, query service |
| API | MockMvc — status codes and DTO shape |
| Integration | Full stack with fixture files |

Put calculation assertions in unit tests, not only in controllers.

---

## Non-goals

- No JPA / database
- No security layer
- No changes to the supplied frontend
