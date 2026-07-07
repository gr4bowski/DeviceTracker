package com.example.gpstracker.device;

import com.example.gpstracker.common.ApiExceptions.DeviceNotFoundException;
import com.example.gpstracker.common.ApiExceptions.DuplicateDeviceException;
import com.example.gpstracker.device.dto.DeviceResponse;
import com.example.gpstracker.device.dto.RegisterDeviceRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository;

    public DeviceService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    @Transactional
    public DeviceResponse register(RegisterDeviceRequest request) {
        if (deviceRepository.existsByUniqueIdentifier(request.getUniqueIdentifier())) {
            throw new DuplicateDeviceException(request.getUniqueIdentifier());
        }

        Device device = new Device(
                UUID.randomUUID(),
                request.getUniqueIdentifier(),
                request.getName(),
                request.getType(),
                Instant.now());

        try {
            deviceRepository.save(device);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateDeviceException(request.getUniqueIdentifier());
        }

        return DeviceResponse.from(device);
    }

    @Transactional(readOnly = true)
    public List<DeviceResponse> listDevices() {
        return deviceRepository.findAll().stream()
                .map(DeviceResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DeviceResponse getDevice(UUID id) {
        return DeviceResponse.from(requireDevice(id));
    }

    @Transactional(readOnly = true)
    public Device requireDevice(UUID id) {
        return deviceRepository.findById(id)
                .orElseThrow(() -> new DeviceNotFoundException(id));
    }
}
