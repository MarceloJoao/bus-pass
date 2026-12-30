package io.transportproject.Transport.controller;

import io.transportproject.Transport.dto.request.CreateTripRequest;
import io.transportproject.Transport.dto.request.UpdateTripRequest;
import io.transportproject.Transport.dto.response.TripResponse;
import io.transportproject.Transport.entity.TripType;
import io.transportproject.Transport.service.TripService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/trips")
@RequiredArgsConstructor
public class TripController {

    private final TripService service;

    @PostMapping
    public ResponseEntity<TripResponse> create(@Valid @RequestBody CreateTripRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TripResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTripRequest request
    ) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @GetMapping
    public ResponseEntity<List<TripResponse>> list(@RequestParam(required = false) TripType type) {
        if (type != null) {
            return ResponseEntity.ok(service.listByType(type));
        }
        return ResponseEntity.ok(service.listAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TripResponse> search(@PathVariable Long id) {
        return ResponseEntity.ok(service.searchById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
