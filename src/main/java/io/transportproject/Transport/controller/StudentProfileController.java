package io.transportproject.Transport.controller;

import io.transportproject.Transport.dto.request.UpsertStudentProfileRequest;
import io.transportproject.Transport.dto.response.StudentProfileResponse;
import io.transportproject.Transport.service.StudentProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/students")
@RequiredArgsConstructor
public class StudentProfileController {

    private final StudentProfileService service;

    @PutMapping("/{userId}/profile")
    public ResponseEntity<StudentProfileResponse> upsert(
            @PathVariable Long userId,
            @Valid @RequestBody UpsertStudentProfileRequest request
    ) {
        return ResponseEntity.ok(service.upsert(userId, request));
    }

    @GetMapping("/{userId}/profile")
    public ResponseEntity<StudentProfileResponse> findByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(service.findByUserId(userId));
    }
}
