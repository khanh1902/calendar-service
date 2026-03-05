--liquibase formatted sql

--changeset vankhanh.dev@gmail.com.vn:init-calendar-events
CREATE TABLE "calendar_events" (
    "id" BIGSERIAL PRIMARY KEY,
    "title" VARCHAR(255) NOT NULL,
    "start_at" TIMESTAMPTZ NOT NULL,
    "end_at" TIMESTAMPTZ NOT NULL,
    "timezone" VARCHAR(100) NOT NULL,
    "type" VARCHAR(50) NOT NULL,
    "owner_id" VARCHAR(255) NOT NULL,
    "notes" TEXT,
    "location" VARCHAR(255),
    "attendees" TEXT,
    "created_at" TIMESTAMPTZ,
    "updated_at" TIMESTAMPTZ
);

COMMENT ON TABLE "calendar_events" IS 'Calendar events table';

COMMENT ON COLUMN "calendar_events"."id" IS 'Primary key';
COMMENT ON COLUMN "calendar_events"."title" IS 'Event title';
COMMENT ON COLUMN "calendar_events"."start_at" IS 'Event start time';
COMMENT ON COLUMN "calendar_events"."end_at" IS 'Event end time';
COMMENT ON COLUMN "calendar_events"."timezone" IS 'IANA timezone';
COMMENT ON COLUMN "calendar_events"."type" IS 'Event type: APPOINTMENT or BLOCK';
COMMENT ON COLUMN "calendar_events"."owner_id" IS 'Owner of the calendar event';
COMMENT ON COLUMN "calendar_events"."notes" IS 'Additional notes';
COMMENT ON COLUMN "calendar_events"."location" IS 'Event location';
COMMENT ON COLUMN "calendar_events"."attendees" IS 'List of attendees';
COMMENT ON COLUMN "calendar_events"."created_at" IS 'Creation timestamp';
COMMENT ON COLUMN "calendar_events"."updated_at" IS 'Last update timestamp';

--changeset vankhanh.dev@gmail.com.vn:add-calendar-index
CREATE INDEX "idx_calendar_events_owner_time" ON "calendar_events" ("owner_id", "start_at", "end_at");