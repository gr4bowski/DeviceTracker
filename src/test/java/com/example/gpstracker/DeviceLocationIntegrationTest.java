package com.example.gpstracker;

import com.example.gpstracker.device.DeviceType;
import com.example.gpstracker.device.dto.RegisterDeviceRequest;
import com.example.gpstracker.location.dto.SubmitLocationRequest;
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

import java.time.Instant;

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
        ResponseEntity<JsonNode> response = register("Device 1", DeviceType.TRACKER, "imei-1");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().get("uniqueIdentifier").asText()).isEqualTo("imei-1");
    }

    @Test
    void rejectsDuplicateUniqueIdentifier() throws Exception {
        register("Device A", DeviceType.OTHER, "dupe-1");

        ResponseEntity<JsonNode> second = register("Device B", DeviceType.OTHER, "dupe-1");

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void submitsAndReadsBackTheCurrentLocation() throws Exception {
        String deviceId = register("Device 2", DeviceType.TRACKER, "imei-2").getBody().get("id").asText();

        ResponseEntity<Void> submitted = submitLocation(deviceId, 52.193633, 20.929910, Instant.parse("2026-07-05T10:15:30Z"));
        assertThat(submitted.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        ResponseEntity<JsonNode> current = rest.getForEntity(
                "/api/v1/devices/" + deviceId + "/locations/current", JsonNode.class);
        assertThat(current.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(current.getBody().get("latitude").asDouble()).isEqualTo(52.193633);
        assertThat(current.getBody().get("longitude").asDouble()).isEqualTo(20.929910);
    }

    @Test
    void submittedLocationShowsUpInHistory() throws Exception {
        String deviceId = register("Device 3", DeviceType.TRACKER, "imei-3").getBody().get("id").asText();
        submitLocation(deviceId, 52.193633, 20.929910, Instant.parse("2026-07-07T00:00:00Z"));

        ResponseEntity<JsonNode> history = rest.getForEntity(
                "/api/v1/devices/" + deviceId + "/locations", JsonNode.class);

        assertThat(history.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(history.getBody()).hasSize(1);
    }

    @Test
    void rejectsALocationForAnUnknownDevice() throws Exception {
        String unknownId = "00000000-0000-0000-0000-000000000000";

        ResponseEntity<Void> response = submitLocation(unknownId, 10.0, 10.0, Instant.now());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void rejectsAnOutOfRangeLatitude() throws Exception {
        String deviceId = register("Device 4", DeviceType.OTHER, "imei-4").getBody().get("id").asText();

        ResponseEntity<Void> response = submitLocation(deviceId, 120.0, 21.0, Instant.now());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    private ResponseEntity<JsonNode> register(String name, DeviceType type, String uniqueIdentifier) throws Exception {
        RegisterDeviceRequest request = new RegisterDeviceRequest();
        request.setName(name);
        request.setType(type);
        request.setUniqueIdentifier(uniqueIdentifier);

        return rest.postForEntity("/api/v1/devices", jsonBody(request), JsonNode.class);
    }

    private ResponseEntity<Void> submitLocation(String deviceId, double latitude, double longitude, Instant timestamp) throws Exception {
        SubmitLocationRequest request = new SubmitLocationRequest();
        request.setLatitude(latitude);
        request.setLongitude(longitude);
        request.setTimestamp(timestamp);

        return rest.postForEntity("/api/v1/devices/" + deviceId + "/locations", jsonBody(request), Void.class);
    }

    private HttpEntity<String> jsonBody(Object payload) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(objectMapper.writeValueAsString(payload), headers);
    }
}
