package com.example.gpstracker.location;

import com.example.gpstracker.common.ApiExceptions.DeviceNotFoundException;
import com.example.gpstracker.common.ApiExceptions.InvalidSignatureException;
import com.example.gpstracker.common.ApiExceptions.NoCurrentLocationException;
import com.example.gpstracker.common.ApiExceptions.ValidationException;
import com.example.gpstracker.device.Device;
import com.example.gpstracker.device.DeviceRepository;
import com.example.gpstracker.location.dto.LocationResponse;
import com.example.gpstracker.location.dto.SubmitLocationRequest;
import com.example.gpstracker.security.SignatureService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LocationService {

    private final DeviceRepository deviceRepository;
    private final LocationRepository locationRepository;
    private final LatestLocationRepository latestLocationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final SignatureService signatureService;
    private final Duration maxFutureSkew;

    public LocationService(DeviceRepository deviceRepository,
                           LocationRepository locationRepository,
                           LatestLocationRepository latestLocationRepository,
                           ApplicationEventPublisher eventPublisher,
                           SignatureService signatureService,
                           @Value("${app.location.max-future-skew}") Duration maxFutureSkew) {
        this.deviceRepository = deviceRepository;
        this.locationRepository = locationRepository;
        this.latestLocationRepository = latestLocationRepository;
        this.eventPublisher = eventPublisher;
        this.signatureService = signatureService;
        this.maxFutureSkew = maxFutureSkew;
    }

    @Transactional
    public void submitLocation(UUID deviceId, String signature, SubmitLocationRequest request) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new DeviceNotFoundException(deviceId));

        if (!signatureService.verify(device.getPublicKey(), request.toSignedMessage(deviceId), signature)) {
            throw new InvalidSignatureException();
        }

        Instant now = Instant.now();
        if (request.getTimestamp().isAfter(now.plus(maxFutureSkew))) {
            throw new ValidationException("timestamp is too far in the future");
        }

        locationRepository.save(
            new Location(deviceId, request.getLatitude(), request.getLongitude(), request.getTimestamp(), now));

        latestLocationRepository.findById(deviceId)
                .map(existing -> {existing.update(request.getLatitude(), request.getLongitude(), request.getTimestamp(), now);
                    return existing;
                })
                .orElseGet(() -> latestLocationRepository.save(
                    new LatestLocation(deviceId, request.getLatitude(), request.getLongitude(),request.getTimestamp(), now)));

        eventPublisher.publishEvent(
            new LocationRecordedEvent(deviceId, request.getLatitude(), request.getLongitude(), request.getTimestamp()));
    }

    @Transactional(readOnly = true)
    public LocationResponse getCurrentLocation(UUID deviceId) {
        if (!deviceRepository.existsById(deviceId)) {
            throw new DeviceNotFoundException(deviceId);
        }

        return latestLocationRepository.findById(deviceId)
                .map(LocationResponse::from)
                .orElseThrow(() -> new NoCurrentLocationException(deviceId));
    }

    @Transactional(readOnly = true)
    public List<LocationResponse> getLocationHistory(UUID deviceId) {
        if (!deviceRepository.existsById(deviceId)) {
            throw new DeviceNotFoundException(deviceId);
        }

        return locationRepository.findByDeviceIdOrderByRecordedAtDesc(deviceId)
                .stream()
                .map(LocationResponse::from)
                .collect(Collectors.toList());
    }
}
