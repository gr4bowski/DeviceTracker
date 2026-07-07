package com.example.gpstracker.location;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LocationRepository extends JpaRepository<Location, Long> {
    List<Location> findByDeviceIdOrderByRecordedAtDesc(UUID deviceId);
}
