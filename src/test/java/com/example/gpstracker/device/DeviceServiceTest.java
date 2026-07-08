package com.example.gpstracker.device;

import com.example.gpstracker.common.ApiExceptions.DuplicateDeviceException;
import com.example.gpstracker.common.ApiExceptions.ValidationException;
import com.example.gpstracker.device.dto.DeviceResponse;
import com.example.gpstracker.device.dto.RegisterDeviceRequest;
import com.example.gpstracker.security.SignatureService;
import com.example.gpstracker.security.TestSignatures;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DeviceServiceTest {

    private final DeviceRepository deviceRepository = mock(DeviceRepository.class);
    private final DeviceService deviceService = new DeviceService(deviceRepository, new SignatureService());

    @Test
    void registersANewDevice() {
        RegisterDeviceRequest request = new RegisterDeviceRequest();
        request.setName("tracker 1");
        request.setType(DeviceType.TRACKER);
        request.setUniqueIdentifier("imei-123");
        request.setPublicKey(TestSignatures.publicKeyBase64(TestSignatures.generateKeyPair()));

        when(deviceRepository.existsByUniqueIdentifier("imei-123")).thenReturn(false);

        DeviceResponse response = deviceService.register(request);

        assertThat(response.getUniqueIdentifier()).isEqualTo("imei-123");
        assertThat(response.getType()).isEqualTo(DeviceType.TRACKER);
    }

    @Test
    void rejectsADuplicateIdentifier() {
        RegisterDeviceRequest request = new RegisterDeviceRequest();
        request.setName("tracker 2");
        request.setType(DeviceType.TRACKER);
        request.setUniqueIdentifier("imei-123");
        request.setPublicKey(TestSignatures.publicKeyBase64(TestSignatures.generateKeyPair()));

        when(deviceRepository.existsByUniqueIdentifier("imei-123")).thenReturn(true);

        assertThatThrownBy(() -> deviceService.register(request))
                .isInstanceOf(DuplicateDeviceException.class);
    }

    @Test
    void rejectsAMalformedPublicKey() {
        RegisterDeviceRequest request = new RegisterDeviceRequest();
        request.setName("tracker 3");
        request.setType(DeviceType.TRACKER);
        request.setUniqueIdentifier("imei-456");
        request.setPublicKey("not-a-real-key");

        assertThatThrownBy(() -> deviceService.register(request))
                .isInstanceOf(ValidationException.class);
    }
}
