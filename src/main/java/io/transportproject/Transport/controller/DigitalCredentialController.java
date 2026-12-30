package io.transportproject.Transport.controller;

import io.transportproject.Transport.dto.request.RenewCredentialRequest;
import io.transportproject.Transport.dto.request.RevokeCredentialRequest;
import io.transportproject.Transport.dto.response.CredentialVerificationResponse;
import io.transportproject.Transport.dto.response.DigitalCredentialResponse;
import io.transportproject.Transport.dto.response.StudentCredentialStatusResponse;
import io.transportproject.Transport.service.DigitalCredentialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/credentials")
@RequiredArgsConstructor
public class DigitalCredentialController {

    private final DigitalCredentialService service;

    @GetMapping("/user/{userId}")
    public ResponseEntity<StudentCredentialStatusResponse> getStudentCredentialStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getStudentCredentialStatus(userId));
    }

    @GetMapping("/verify/{token}")
    public ResponseEntity<CredentialVerificationResponse> verifyByToken(@PathVariable String token) {
        return ResponseEntity.ok(service.verifyByToken(token));
    }

    @PutMapping("/user/{userId}/revoke")
    public ResponseEntity<DigitalCredentialResponse> revoke(
            @PathVariable Long userId,
            @Valid @RequestBody(required = false) RevokeCredentialRequest request
    ) {
        String reason = request != null ? request.getRevocationReason() : null;
        return ResponseEntity.ok(service.revoke(userId, reason));
    }

    @PutMapping("/user/{userId}/renew")
    public ResponseEntity<DigitalCredentialResponse> renew(
            @PathVariable Long userId,
            @Valid @RequestBody(required = false) RenewCredentialRequest request
    ) {
        LocalDateTime customValidUntil = request != null ? request.getValidUntil() : null;
        return ResponseEntity.ok(service.renew(userId, customValidUntil));
    }
}
