package com.example.gpstracker.location;

import com.example.gpstracker.location.dto.LocationResponse;
import com.example.gpstracker.location.dto.SubmitLocationRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/devices/{deviceId}/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @PostMapping
    public ResponseEntity<Void> submit(@PathVariable UUID deviceId,
                                        @RequestHeader("X-Signature") String signature,
                                        @Valid @RequestBody SubmitLocationRequest request) {

        locationService.submitLocation(deviceId, signature, request);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/current")
    @ResponseStatus(HttpStatus.OK)
    public LocationResponse getCurrent(@PathVariable UUID deviceId) {
        return locationService.getCurrentLocation(deviceId);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<LocationResponse> getHistory(@PathVariable UUID deviceId) {
        return locationService.getLocationHistory(deviceId);
    }
}
