package com.example.gpstracker.common;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Arrays;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ApiExceptions.DeviceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ApiExceptions.DeviceNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ApiExceptions.NoCurrentLocationException.class)
    public ResponseEntity<ErrorResponse> handleNoLocation(ApiExceptions.NoCurrentLocationException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(ApiExceptions.DuplicateDeviceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicate(ApiExceptions.DuplicateDeviceException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ApiExceptions.ValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(ApiExceptions.ValidationException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ApiExceptions.InvalidSignatureException.class)
    public ResponseEntity<ErrorResponse> handleInvalidSignature(ApiExceptions.InvalidSignatureException ex) {
        return build(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBeanValidation(MethodArgumentNotValidException ex) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .collect(Collectors.joining("; "));
        return build(HttpStatus.BAD_REQUEST, details.isEmpty() ? "Validation failed" : details);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedRequest(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof InvalidFormatException) {
            return build(HttpStatus.BAD_REQUEST, formatInvalidFormat((InvalidFormatException) ex.getCause()));
        }
        return build(HttpStatus.BAD_REQUEST, "Malformed request body");
    }

    private String formatInvalidFormat(InvalidFormatException ex) {
        String field = ex.getPath().isEmpty() ? "request" : ex.getPath().get(0).getFieldName();
        String message = field + ": invalid value '" + ex.getValue() + "'";
        if (ex.getTargetType() != null && ex.getTargetType().isEnum()) {
            message += ", must be one of " + Arrays.toString(ex.getTargetType().getEnumConstants());
        }
        return message;
    }

    private String formatFieldError(FieldError fe) {
        return fe.getField() + ": " + fe.getDefaultMessage();
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message) {
        ErrorResponse body = new ErrorResponse(status.value(), status.getReasonPhrase(), message);
        return ResponseEntity.status(status).body(body);
    }
}
