# Candidate backend (Java + Spring Boot)

Spring Boot backend for the aircraft turn performance API.

Design docs: [`REQUIREMENTS.md`](REQUIREMENTS.md), [`TECH_DESIGN.md`](TECH_DESIGN.md).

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

### Implemented

| Method | Path | Status |
|--------|------|--------|
| GET | `/api/airports/slas` | Implemented |
| GET | `/api/airports/performance?from=&to=` | Stub |
| GET | `/api/airports/{airportCode}/performance?from=&to=` | Stub |

Quick check:

```bash
curl http://localhost:8080/api/airports/slas
```

## Tests

```bash
cd backend
mvn test
```
