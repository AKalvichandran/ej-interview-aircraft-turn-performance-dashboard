# Candidate backend (Java + Spring Boot)

Spring Boot backend for the aircraft turn performance API.

Design doc: [`TECH_DESIGN.md`](TECH_DESIGN.md). Full response shapes: [`../docs/api-contract.md`](../docs/api-contract.md).

## Requirements

- JDK 17+
- Maven 3.9+

## Run

From the `backend/` directory (so default `../data/...` paths resolve):

```bash
cd backend
mvn spring-boot:run
```

Server: [http://localhost:8080](http://localhost:8080)

Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)  
OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

## High-level API

Base path: `/api/airports`  
Performance date filters use inclusive local dates (`YYYY-MM-DD`) on the turn’s arrival date.

| Method | Path | Status | Description |
|--------|------|--------|-------------|
| `GET` | `/api/airports/slas` | Implemented | All airport SLA targets |
| `GET` | `/api/airports/performance?from=&to=` | Implemented | Turn performance summary per airport in range |
| `GET` | `/api/airports/{airportCode}/performance?from=&to=` | Implemented | Single-airport summary plus turn/operation detail |

### `GET /api/airports/slas`

Returns every airport SLA:

```json
[
  { "airportCode": "LGW", "targetTurnMinutes": 40 }
]
```

```bash
curl http://localhost:8080/api/airports/slas
```

### `GET /api/airports/performance?from=&to=`

Returns KPIs for each airport that has turns in the inclusive range, including `dailyPerformance`:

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

```bash
curl "http://localhost:8080/api/airports/performance?from=2026-08-03&to=2026-08-09"
```

### `GET /api/airports/{airportCode}/performance?from=&to=`

Same summary fields for one airport, plus `turns[]` with `operations[]`:

```bash
curl "http://localhost:8080/api/airports/LGW/performance?from=2026-08-03&to=2026-08-09"
```

### Errors

| Case | HTTP |
|------|------|
| Missing / invalid `from` or `to`, or `from` > `to` | `400` |
| Unknown `airportCode` | `404` |

CORS allows the Vite frontend origin (`http://localhost:5173`).

## Tests

```bash
cd backend
mvn test
```
