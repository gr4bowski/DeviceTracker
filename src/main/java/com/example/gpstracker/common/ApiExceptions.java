package com.example.gpstracker.common;

import java.util.UUID;

public final class ApiExceptions {

    private ApiExceptions() {
    }

    public static class DeviceNotFoundException extends RuntimeException {
        public DeviceNotFoundException(UUID id) {
            super("Device not found: " + id);
        }
    }

    public static class DuplicateDeviceException extends RuntimeException {
        public DuplicateDeviceException(String uniqueIdentifier) {
            super("Device already registered with identifier: " + uniqueIdentifier);
        }
    }

    public static class NoCurrentLocationException extends RuntimeException {
        public NoCurrentLocationException(UUID deviceId) {
            super("No location reported yet for device: " + deviceId);
        }
    }

    public static class InvalidSignatureException extends RuntimeException {
        public InvalidSignatureException() {
            super("Missing or invalid location signature");
        }
    }

    public static class ValidationException extends RuntimeException {
        public ValidationException(String message) {
            super(message);
        }
    }
}
