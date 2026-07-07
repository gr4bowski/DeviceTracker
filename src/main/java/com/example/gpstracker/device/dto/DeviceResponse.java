package com.example.gpstracker.device.dto;

import com.example.gpstracker.device.Device;
import com.example.gpstracker.device.DeviceType;

import java.time.Instant;
import java.util.UUID;

public class DeviceResponse {

    private final UUID id;
    private final String uniqueIdentifier;
    private final String name;
    private final DeviceType type;
    private final Instant createdAt;

    public DeviceResponse(UUID id, String uniqueIdentifier, String name, DeviceType type, Instant createdAt) {
        this.id = id;
        this.uniqueIdentifier = uniqueIdentifier;
        this.name = name;
        this.type = type;
        this.createdAt = createdAt;
    }

    public static DeviceResponse from(Device device) {
        return new DeviceResponse(
                device.getId(),
                device.getUniqueIdentifier(),
                device.getName(),
                device.getType(),
                device.getCreatedAt());
    }

    public UUID getId() {
        return id;
    }

    public String getUniqueIdentifier() {
        return uniqueIdentifier;
    }

    public String getName() {
        return name;
    }

    public DeviceType getType() {
        return type;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
