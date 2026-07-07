# GPS Tracker

Backend for registering devices and storing their GPS positions.

Java 11 + Spring Boot 2.7 + Spring Data JPA + PostgreSQL + Flyway.

## Running

```bash
docker compose up --build
```

API is at `http://localhost:8080`. Postgres comes up with it and Flyway applies the schema on
startup.

Without Docker: set `DB_URL`, `DB_USER`, `DB_PASSWORD` and run `mvn spring-boot:run` against a
local Postgres.

## API

Base path: `/api/v1`.
API docs at `/swagger-ui.html` once the app is running (raw spec at `/v3/api-docs`).

| Method | Path                              | Notes                                 |
|--------|-----------------------------------|---------------------------------------|
| POST   | `/devices`                        | register, 409 on duplicate identifier |
| GET    | `/devices`                        | list all                              |
| GET    | `/devices/{id}`                   | 404 if unknown                        |
| POST   | `/devices/{id}/locations`         | 202, 400 on bad coords/timestamp      |
| GET    | `/devices/{id}/locations/current` | last known position, 404 if none      |
| GET    | `/devices/{id}/locations`         | full history, most recent first       |

Register:
```json
{ "name": "tracker 1", "type": "TRACKER", "uniqueIdentifier": "imei-123456789" }
```

Submit a position:
```json
{ "latitude": 52.193633, "longitude": 20.929910, "timestamp": "2026-07-05T10:15:30Z" }
```

## Layout

```
device/     registration, listing, details
location/   position ingest + current-position read
common/     error handling
```

Every submitted position is appended to `locations` (full history) and also upserted into
`latest_locations`, so reading the current position is a single-row lookup instead of a scan
over history. A `LocationRecordedEvent` fires after each save but nothing listens to it yet —
it's there for whenever real-time push gets added.

`mvn test` also runs an integration test now (Testcontainers, real Postgres, real HTTP calls), needs Docker running.

## TODO

- auth (right now anyone who knows a device id can post locations for it)
- real-time endpoint (WebSocket/SSE) off the `LocationRecordedEvent`
