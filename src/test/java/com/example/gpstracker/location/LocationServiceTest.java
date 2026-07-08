package com.example.gpstracker.location;

import com.example.gpstracker.common.ApiExceptions.DeviceNotFoundException;
import com.example.gpstracker.common.ApiExceptions.InvalidSignatureException;
import com.example.gpstracker.common.ApiExceptions.NoCurrentLocationException;
import com.example.gpstracker.common.ApiExceptions.ValidationException;
import com.example.gpstracker.device.Device;
import com.example.gpstracker.device.DeviceRepository;
import com.example.gpstracker.device.DeviceType;
import com.example.gpstracker.location.dto.SubmitLocationRequest;
import com.example.gpstracker.security.SignatureService;
import com.example.gpstracker.security.TestSignatures;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.security.KeyPair;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocationServiceTest {

    private final DeviceRepository deviceRepository = mock(DeviceRepository.class);
    private final LocationRepository locationRepository = mock(LocationRepository.class);
    private final LatestLocationRepository latestLocationRepository = mock(LatestLocationRepository.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final SignatureService signatureService = new SignatureService();
    private final KeyPair keyPair = TestSignatures.generateKeyPair();

    private final LocationService locationService = new LocationService(
            deviceRepository, locationRepository, latestLocationRepository,
            eventPublisher, signatureService, Duration.ofMinutes(5));

    @Test
    void rejectsALocationForAnUnknownDevice() {
        UUID deviceId = UUID.randomUUID();
        when(deviceRepository.findById(deviceId)).thenReturn(Optional.empty());

        SubmitLocationRequest request = locationAt(Instant.now());
        String signature = TestSignatures.sign(keyPair.getPrivate(), request.toSignedMessage(deviceId));

        assertThatThrownBy(() -> locationService.submitLocation(deviceId, signature, request))
                .isInstanceOf(DeviceNotFoundException.class);
    }

    @Test
    void rejectsAnInvalidSignature() {
        UUID deviceId = UUID.randomUUID();
        when(deviceRepository.findById(deviceId)).thenReturn(Optional.of(mockDevice(deviceId)));

        assertThatThrownBy(() -> locationService.submitLocation(deviceId, "invalid-signature", locationAt(Instant.now())))
                .isInstanceOf(InvalidSignatureException.class);
    }

    @Test
    void rejectsATimestampTooFarInTheFuture() {
        UUID deviceId = UUID.randomUUID();
        when(deviceRepository.findById(deviceId)).thenReturn(Optional.of(mockDevice(deviceId)));

        SubmitLocationRequest request = locationAt(Instant.now().plus(Duration.ofHours(1)));
        String signature = TestSignatures.sign(keyPair.getPrivate(), request.toSignedMessage(deviceId));

        assertThatThrownBy(() -> locationService.submitLocation(deviceId, signature, request))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void hasNoCurrentLocationWhenDeviceNeverReportedOne() {
        UUID deviceId = UUID.randomUUID();
        when(deviceRepository.existsById(deviceId)).thenReturn(true);
        when(latestLocationRepository.findById(deviceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> locationService.getCurrentLocation(deviceId))
                .isInstanceOf(NoCurrentLocationException.class);
    }

    private SubmitLocationRequest locationAt(Instant timestamp) {
        SubmitLocationRequest request = new SubmitLocationRequest();
        request.setLatitude(52.0);
        request.setLongitude(21.0);
        request.setTimestamp(timestamp);
        return request;
    }

    private Device mockDevice(UUID deviceId) {
        return new Device(deviceId, "imei-test", "test device", DeviceType.OTHER,
                TestSignatures.publicKeyBase64(keyPair), Instant.now());
    }
}
