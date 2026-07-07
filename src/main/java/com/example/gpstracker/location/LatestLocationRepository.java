package com.example.gpstracker.location;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LatestLocationRepository extends JpaRepository<LatestLocation, UUID> {
}
