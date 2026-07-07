package com.example.gpstracker.location;

import java.time.Instant;
import java.util.UUID;

// published after a location is saved, no listeners yet
public class LocationRecordedEvent {

    private final UUID deviceId;
    private final double latitude;
    private final double longitude;
    private final Instant recordedAt;

    public LocationRecordedEvent(UUID deviceId, double latitude, double longitude, Instant recordedAt) {
        this.deviceId = deviceId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.recordedAt = recordedAt;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
