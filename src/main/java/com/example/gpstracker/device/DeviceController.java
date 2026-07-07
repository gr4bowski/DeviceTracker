package com.example.gpstracker.device;

import com.example.gpstracker.device.dto.DeviceResponse;
import com.example.gpstracker.device.dto.RegisterDeviceRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import javax.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @PostMapping
    public ResponseEntity<DeviceResponse> register(
            @Valid @RequestBody RegisterDeviceRequest request,
            UriComponentsBuilder uriBuilder) {

        DeviceResponse result = deviceService.register(request);
        URI location = uriBuilder.path("/api/v1/devices/{id}")
                .buildAndExpand(result.getId())
                .toUri();
        return ResponseEntity.created(location).body(result);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<DeviceResponse> listDevices() {
        return deviceService.listDevices();
    }

    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public DeviceResponse getDevice(@PathVariable UUID id) {
        return deviceService.getDevice(id);
    }
}
