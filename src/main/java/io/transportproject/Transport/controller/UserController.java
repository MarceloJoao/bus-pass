package io.transportproject.Transport.controller;

import io.transportproject.Transport.dto.request.CreateUserRequest;
import io.transportproject.Transport.dto.request.UpdateUserPhoneRequest;
import io.transportproject.Transport.dto.response.UserResponse;
import io.transportproject.Transport.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @PostMapping
    public ResponseEntity<UserResponse> create(
            @Valid @RequestBody CreateUserRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(request));
    }

    @GetMapping
    public ResponseEntity<List<UserResponse>> list() {
        return ResponseEntity.ok(service.listAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @PatchMapping("/{id}/phone")
    public ResponseEntity<UserResponse> updatePhone(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserPhoneRequest request
    ) {
        return ResponseEntity.ok(service.updatePhone(id, request));
    }
}