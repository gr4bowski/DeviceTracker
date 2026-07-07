package com.example.gpstracker.location;

import com.example.gpstracker.common.ApiExceptions.DeviceNotFoundException;
import com.example.gpstracker.common.ApiExceptions.NoCurrentLocationException;
import com.example.gpstracker.common.ApiExceptions.ValidationException;
import com.example.gpstracker.device.DeviceRepository;
import com.example.gpstracker.location.dto.SubmitLocationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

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

    private final LocationService locationService = new LocationService(
            deviceRepository, locationRepository, latestLocationRepository,
            eventPublisher, Duration.ofMinutes(5));

    @Test
    void rejectsALocationForAnUnknownDevice() {
        UUID deviceId = UUID.randomUUID();
        when(deviceRepository.existsById(deviceId)).thenReturn(false);

        assertThatThrownBy(() -> locationService.submitLocation(deviceId, locationAt(Instant.now())))
                .isInstanceOf(DeviceNotFoundException.class);
    }

    @Test
    void rejectsATimestampTooFarInTheFuture() {
        UUID deviceId = UUID.randomUUID();
        when(deviceRepository.existsById(deviceId)).thenReturn(true);

        Instant tooFarAhead = Instant.now().plus(Duration.ofHours(1));

        assertThatThrownBy(() -> locationService.submitLocation(deviceId, locationAt(tooFarAhead)))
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
}
