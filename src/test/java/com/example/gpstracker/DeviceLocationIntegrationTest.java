package com.example.gpstracker;

import com.example.gpstracker.device.DeviceType;
import com.example.gpstracker.device.dto.RegisterDeviceRequest;
import com.example.gpstracker.location.dto.SubmitLocationRequest;
import com.example.gpstracker.security.TestSignatures;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.security.KeyPair;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DeviceLocationIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:14-alpine");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registersANewDevice() throws Exception {
        KeyPair keyPair = TestSignatures.generateKeyPair();
        ResponseEntity<JsonNode> response = register("Device 1", DeviceType.TRACKER, "imei-1", keyPair);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().get("uniqueIdentifier").asText()).isEqualTo("imei-1");
    }

    @Test
    void rejectsDuplicateUniqueIdentifier() throws Exception {
        register("Device 2", DeviceType.OTHER, "imei-2", TestSignatures.generateKeyPair());

        ResponseEntity<JsonNode> second = register("Device 2", DeviceType.OTHER, "imei-2", TestSignatures.generateKeyPair());

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void submitsAndReadsBackTheCurrentLocation() throws Exception {
        KeyPair keyPair = TestSignatures.generateKeyPair();
        String deviceId = register("Device 3", DeviceType.TRACKER, "imei-3", keyPair).getBody().get("id").asText();

        ResponseEntity<Void> submitted = submitLocation(
                deviceId, 52.193633, 20.929910, Instant.parse("2026-07-05T10:15:30Z"), keyPair.getPrivate());
        assertThat(submitted.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        ResponseEntity<JsonNode> current = rest.getForEntity(
                "/api/v1/devices/" + deviceId + "/locations/current", JsonNode.class);
        assertThat(current.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(current.getBody().get("latitude").asDouble()).isEqualTo(52.193633);
        assertThat(current.getBody().get("longitude").asDouble()).isEqualTo(20.929910);
    }

    @Test
    void submittedLocationShowsUpInHistory() throws Exception {
        KeyPair keyPair = TestSignatures.generateKeyPair();
        String deviceId = register("Device 4", DeviceType.TRACKER, "imei-4", keyPair).getBody().get("id").asText();
        submitLocation(deviceId, 52.193633, 20.929910, Instant.parse("2026-07-07T00:00:00Z"), keyPair.getPrivate());

        ResponseEntity<JsonNode> history = rest.getForEntity(
                "/api/v1/devices/" + deviceId + "/locations", JsonNode.class);

        assertThat(history.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(history.getBody()).hasSize(1);
    }

    @Test
    void rejectsALocationForAnUnknownDevice() throws Exception {
        String unknownId = "00000000-0000-0000-0000-000000000000";
        KeyPair keyPair = TestSignatures.generateKeyPair();

        ResponseEntity<Void> response = submitLocation(unknownId, 52.193633, 20.929910, Instant.now(), keyPair.getPrivate());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsAnOutOfRangeLatitude() throws Exception {
        KeyPair keyPair = TestSignatures.generateKeyPair();
        String deviceId = register("Device 5", DeviceType.OTHER, "imei-5", keyPair).getBody().get("id").asText();

        ResponseEntity<Void> response = submitLocation(deviceId, 120.0, 20.929910, Instant.now(), keyPair.getPrivate());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void rejectsALocationSignedWithTheWrongKey() throws Exception {
        KeyPair registeredKeyPair = TestSignatures.generateKeyPair();
        KeyPair otherKeyPair = TestSignatures.generateKeyPair();
        String deviceId = register("Device 6", DeviceType.TRACKER, "imei-6", registeredKeyPair)
                .getBody().get("id").asText();

        ResponseEntity<Void> response = submitLocation(
                deviceId, 52.193633, 20.929910, Instant.now(), otherKeyPair.getPrivate());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private ResponseEntity<JsonNode> register(String name, DeviceType type, String uniqueIdentifier, KeyPair keyPair) throws Exception {
        RegisterDeviceRequest request = new RegisterDeviceRequest();
        request.setName(name);
        request.setType(type);
        request.setUniqueIdentifier(uniqueIdentifier);
        request.setPublicKey(TestSignatures.publicKeyBase64(keyPair));

        return rest.postForEntity("/api/v1/devices", jsonBody(request), JsonNode.class);
    }

    private ResponseEntity<Void> submitLocation(String deviceId, double latitude, double longitude,
                                                 Instant timestamp, PrivateKey signingKey) throws Exception {
        SubmitLocationRequest request = new SubmitLocationRequest();
        request.setLatitude(latitude);
        request.setLongitude(longitude);
        request.setTimestamp(timestamp);
        String signature = TestSignatures.sign(signingKey, request.toSignedMessage(UUID.fromString(deviceId)));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("X-Signature", signature);
        return rest.postForEntity("/api/v1/devices/" + deviceId + "/locations",
                new HttpEntity<>(objectMapper.writeValueAsString(request), headers), Void.class);
    }

    private HttpEntity<String> jsonBody(Object payload) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(objectMapper.writeValueAsString(payload), headers);
    }
}
