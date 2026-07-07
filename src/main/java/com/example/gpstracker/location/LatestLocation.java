package com.example.gpstracker.location;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;
import java.util.UUID;

// one row per device, holds its most recent position
@Entity
@Table(name = "latest_locations")
public class LatestLocation {

    @Id
    @Column(name = "device_id")
    private UUID deviceId;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    protected LatestLocation() {
        // for JPA
    }

    public LatestLocation(UUID deviceId, double latitude, double longitude, Instant recordedAt, Instant receivedAt) {
        this.deviceId = deviceId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.recordedAt = recordedAt;
        this.receivedAt = receivedAt;
    }

    public void update(double latitude, double longitude, Instant recordedAt, Instant receivedAt) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.recordedAt = recordedAt;
        this.receivedAt = receivedAt;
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
