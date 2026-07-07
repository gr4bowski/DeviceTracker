package com.example.gpstracker.location.dto;

import com.example.gpstracker.location.LatestLocation;
import com.example.gpstracker.location.Location;

import java.time.Instant;
import java.util.UUID;

public class LocationResponse {

    private final UUID deviceId;
    private final double latitude;
    private final double longitude;
    private final Instant recordedAt;
    private final Instant receivedAt;

    public LocationResponse(UUID deviceId, double latitude, double longitude, Instant recordedAt, Instant receivedAt) {
        this.deviceId = deviceId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.recordedAt = recordedAt;
        this.receivedAt = receivedAt;
    }

    public static LocationResponse from(LatestLocation l) {
        return new LocationResponse(l.getDeviceId(), l.getLatitude(), l.getLongitude(), l.getRecordedAt(), l.getReceivedAt());
    }

    public static LocationResponse from(Location l) {
        return new LocationResponse(l.getDeviceId(), l.getLatitude(), l.getLongitude(), l.getRecordedAt(), l.getReceivedAt());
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

    public Instant getReceivedAt() {
        return receivedAt;
    }
}
