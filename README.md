# Calendar Service

A REST API for managing calendar events and querying availability slots.

## Tech Stack

- Java 21
- Spring Boot 3.4.2
- Spring Data JPA (Hibernate)
- PostgreSQL
- Liquibase (database migrations)
- MapStruct (object mapping)
- Lombok
- Gradle

## Prerequisites

- JDK 21+
- PostgreSQL

## Database Setup

Create a PostgreSQL database and schema:

```sql
CREATE DATABASE "mb-calendar";
\c mb-calendar
CREATE SCHEMA calendar;
```

Liquibase will run migrations automatically on startup, creating the `calendar_events` table.

## Configuration

Copy `.env.dev` and adjust values as needed:

| Variable | Default | Description |
|---|---|---|
| `APP_PORT` | `8081` | Server port |
| `APP_DB_URL` | `jdbc:postgresql://127.0.0.1:1432/mb-calendar?currentSchema=calendar` | Database URL |
| `APP_DB_USER` | `root` | Database username |
| `APP_DB_PASSWORD` | `root` | Database password |
| `APP_DB_DDL` | `validate` | Hibernate DDL mode |

## Running

```bash
# Development (loads .env.dev)
./gradlew bootRunDev

# Default
./gradlew bootRun
```

## API Endpoints

### Create Event

```
POST /events
```

```json
{
  "title": "Team Meeting",
  "start_at": "2026-03-05T09:00:00Z",
  "end_at": "2026-03-05T10:00:00Z",
  "timezone": "Asia/Ho_Chi_Minh",
  "type": "APPOINTMENT",
  "owner_id": "user-1",
  "notes": "Weekly sync",
  "location": "Room A",
  "attendees": "alice, bob"
}
```

- `type`: `APPOINTMENT` or `BLOCK`
- `APPOINTMENT` type enforces overlap rejection — creating an appointment that overlaps an existing one returns `409 Conflict`.
- `BLOCK` type allows overlapping.
- All datetime fields use UTC (`Instant`).

### List Events

```
GET /events?ownerId=user-1&from=2026-03-05T00:00:00Z&to=2026-03-06T00:00:00Z
```

Returns all events overlapping the given time range for the owner.

### Query Availability

```
POST /availability/query
```

```json
{
  "owner_id": "user-1",
  "from": "2026-03-05T00:00:00Z",
  "to": "2026-03-05T23:59:59Z",
  "timezone": "Asia/Ho_Chi_Minh",
  "working_start": "09:00",
  "working_end": "17:00",
  "slot_minutes": 30
}
```

**Response:**

```json
{
  "data": {
    "timezone": "Asia/Ho_Chi_Minh",
    "available_slots": [
      { "start_at": "2026-03-05T02:00:00Z", "end_at": "2026-03-05T02:30:00Z" },
      { "start_at": "2026-03-05T02:30:00Z", "end_at": "2026-03-05T03:00:00Z" }
    ]
  }
}
```

**How it works:**
1. `from` / `to` — absolute range boundaries in UTC.
2. `timezone` — IANA timezone used to determine calendar day boundaries.
3. `working_start` / `working_end` — local working hours (no timezone), interpreted using the `timezone` field and converted to UTC internally.
4. The algorithm iterates each calendar day, builds a working-hour window, loads busy events from DB (stored in UTC), subtracts busy intervals, and splits free time into fixed-duration slots.

## Database Schema

```
calendar_events
├── id            BIGSERIAL PRIMARY KEY
├── title         VARCHAR(255) NOT NULL
├── start_at      TIMESTAMPTZ NOT NULL
├── end_at        TIMESTAMPTZ NOT NULL
├── timezone      VARCHAR(100) NOT NULL
├── type          VARCHAR(50) NOT NULL     -- APPOINTMENT | BLOCK
├── owner_id      VARCHAR(255) NOT NULL
├── notes         TEXT
├── location      VARCHAR(255)
├── attendees     TEXT
├── created_at    TIMESTAMPTZ
└── updated_at    TIMESTAMPTZ

INDEX: idx_calendar_events_owner_time (owner_id, start_at, end_at)
```

## Testing

```bash
# Run all tests
./gradlew test

# Run with detailed output
./gradlew test testLoggingConfig

# Run specific test class
./gradlew test --tests "co.masterbranch.calendar.service.EventServiceTest"
./gradlew test --tests "co.masterbranch.calendar.service.AvailabilityServiceTest"

# Force re-run (skip cache)
./gradlew test --rerun
```

Test report: `build/reports/tests/test/index.html`

## Project Structure

```
src/main/java/co/masterbranch/
├── calendar/
│   ├── controller/     EventController (REST endpoints)
│   ├── domain/         Event, EventType (JPA entities)
│   ├── dto/
│   │   ├── event/      CreateEventDTO, ListEventDTO
│   │   └── availability/ AvailabilityQueryDTO
│   ├── mapper/         EventMapper (MapStruct)
│   ├── repository/     EventRepository (JPA queries)
│   └── service/        EventService, AvailabilityService
└── common/
    ├── config/
    │   ├── exceptions/  AppBaseException, ConflictException, ...
    │   ├── advisers/    AppWideExceptionHandler
    │   └── validation/  ValidTimezone, TimezoneValidator
    ├── dto/            StandardResponse, StandardPageRequest/Response
    └── domain/         Auditable (base entity with created_at, updated_at)
```# calendar-service
