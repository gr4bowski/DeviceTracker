package com.example.gpstracker.device;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "devices")
public class Device {

    @Id
    private UUID id;

    @Column(name = "unique_identifier", nullable = false, unique = true)
    private String uniqueIdentifier;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeviceType type;

    @Column(name = "public_key", nullable = false)
    private String publicKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Device() {
        // for JPA
    }

    public Device(UUID id, String uniqueIdentifier, String name, DeviceType type, String publicKey, Instant createdAt) {
        this.id = id;
        this.uniqueIdentifier = uniqueIdentifier;
        this.name = name;
        this.type = type;
        this.publicKey = publicKey;
        this.createdAt = createdAt;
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

    public String getPublicKey() {
        return publicKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
