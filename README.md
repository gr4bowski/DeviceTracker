# GPS Tracker

Backend for registering devices and storing their GPS positions.

Java 11 + Spring Boot 2.7 + Spring Data JPA + PostgreSQL + Flyway.

## Running

```bash
docker compose up --build
```

Without Docker: set `DB_URL`, `DB_USER`, `DB_PASSWORD` and run `mvn spring-boot:run` against a
local Postgres.

API is at `http://localhost:8080`. Postgres comes up with it and Flyway applies the schema on
startup.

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
coordinates fixed to 8 decimal places no matter what the JSON body has.

`scripts/demo.sh` generates a keypair, registers a device, signs a location, and submits it,
to be run against a running instance to test the whole flow (needs `openssl`, `curl`).

`scripts/tracker.sh` is the same flow but interactive - run it with no args for a menu, or give
it subcommands (`register`, `submit`, `current`, `history`, `simulate`, ...). Since it makes the
keypair, it keeps each device's private key under `scripts/.tracker/` (gitignored) so you can
come back and submit more locations for a device you registered earlier. `simulate` sends a
handful of drifting points so there's a track to read back. Needs `jq` on top of `openssl` and
`curl`. Point it elsewhere with `TRACKER_API=...`.

## Design notes

Every submitted position is appended to `locations` (full history) and also upserted into
`latest_locations`, so reading the current position is a single-row lookup instead of a scan
over history that keeps growing. Ingest is plain stateless HTTP, so handling more devices is
adding app instances behind a load balancer, not a redesign. `LocationRecordedEvent` fires
after each save but nothing listens to it yet - it's there for whenever a WebSocket push or a
Kafka consumer gets added, without touching the write path.

Reads stay unauthenticated on purpose. The signature only guards writes, since the goal was
stopping spoofed locations, not locking down reads.

## Layout

```
device/     registration, listing, details
location/   location ingest, location read (current or history log)
security/   signature verification
common/     error handling
```

## Tests

```bash
mvn test
```

Unit tests on the services (mocked repositories), plus one integration test that spins up a
real Postgres via Testcontainers and hits the actual HTTP endpoints. Needs Docker running.

## TODO

- real-time endpoint (WebSocket/SSE) on `LocationRecordedEvent`
- key rotation / revocation for devices (currently a public key is set once at registration, forever)
- logging (especially for rejected submissions)
