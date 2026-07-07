CREATE TABLE devices (
    id                UUID         PRIMARY KEY,
    unique_identifier VARCHAR(255) NOT NULL UNIQUE,
    name              VARCHAR(255) NOT NULL,
    type              VARCHAR(64)  NOT NULL,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE locations (
    id          BIGSERIAL        PRIMARY KEY,
    device_id   UUID             NOT NULL REFERENCES devices(id),
    latitude    DOUBLE PRECISION NOT NULL,
    longitude   DOUBLE PRECISION NOT NULL,
    recorded_at TIMESTAMPTZ      NOT NULL,
    received_at TIMESTAMPTZ      NOT NULL DEFAULT now()
);

CREATE INDEX idx_locations_device_recorded ON locations (device_id, recorded_at DESC);

CREATE TABLE latest_locations (
    device_id   UUID             PRIMARY KEY REFERENCES devices(id),
    latitude    DOUBLE PRECISION NOT NULL,
    longitude   DOUBLE PRECISION NOT NULL,
    recorded_at TIMESTAMPTZ      NOT NULL,
    received_at TIMESTAMPTZ      NOT NULL
);
