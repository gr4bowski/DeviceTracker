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

| Method | Path                              | Notes                                     |
|--------|-----------------------------------|-------------------------------------------|
| POST   | `/devices`                        | register, 409 duplicate id, 400 bad key   |
| GET    | `/devices`                        | list all                                  |
| GET    | `/devices/{id}`                   | 404 if unknown                            |
| POST   | `/devices/{id}/locations`         | 202, 401 bad signature, 400 bad coords/ts |
| GET    | `/devices/{id}/locations/current` | last known position, 404 if none          |
| GET    | `/devices/{id}/locations`         | full history, most recent first           |

Register:
```json
{ "name": "tracker 1", "type": "TRACKER", "uniqueIdentifier": "imei-123456789", "publicKey": "..." }
```
publicKey is base64, X.509-encoded, EC/secp256r1.

Submit a position:
```json
{ "latitude": 52.193633, "longitude": 20.929910, "timestamp": "2026-07-07T07:07:07Z" }
```
Also needs `X-Signature` header, SHA256withECDSA over `deviceId|lat|lon|timestamp`,
cooridnates fixed to 8 decimal places no matter what the JSON body has.

`scripts/demo.sh` generates a keypair, registers a device, signs a location, and submits it run it against a running instance to test the whole flow (needs `openssl`, `curl`).

## Layout

```
device/     registration, listing, details
location/   location ingest, location read (current or history log)
common/     error handling
security/   signature verification
```

Every submitted position is appended to `locations` (full history) and also upserted into
`latest_locations`, so reading the current position is a single-row lookup instead of a scan
over history. A `LocationRecordedEvent` fires after each save but nothing listens to it yet.
It's there for whenever real-time push gets added

`mvn test` also runs an integration test now (Testcontainers, real Postgres, real HTTP calls), needs Docker running.

## TODO

- real-time endpoint (WebSocket/SSE) on `LocationRecordedEvent`
- key rotation / revocation for devices (currently a public key is set once at registration, forever)
- verify if the read path should be encrypted as well
