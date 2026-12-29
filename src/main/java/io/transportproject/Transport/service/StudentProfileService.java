package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.UpsertStudentProfileRequest;
import io.transportproject.Transport.dto.response.StudentProfileResponse;
import io.transportproject.Transport.entity.StudentProfile;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.StudentProfileRepository;
import io.transportproject.Transport.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class StudentProfileService {

    private final StudentProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final DigitalCredentialService credentialService;

    @Transactional
    public StudentProfileResponse upsert(Long userId, UpsertStudentProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        StudentProfile profile = profileRepository.findByUserId(userId)
                .orElseGet(() -> {
                    StudentProfile created = new StudentProfile();
                    created.setUser(user);
                    return created;
                });

        profile.setInstituteName(normalizeText(request.getInstituteName()));
        profile.setCourseName(normalizeText(request.getCourseName()));
        profile.setShift(request.getShift());

        StudentProfile saved = profileRepository.save(profile);
        credentialService.evaluateAndSync(userId);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponse findByUserId(Long userId) {
        StudentProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil estudantil não encontrado"));
        return mapToResponse(profile);
    }

    private String normalizeText(String raw) {
        return raw.trim().replaceAll("\\s+", " ");
    }

    private StudentProfileResponse mapToResponse(StudentProfile profile) {
        return StudentProfileResponse.builder()
                .id(profile.getId())
                .userId(profile.getUser().getId())
                .instituteName(profile.getInstituteName())
                .courseName(profile.getCourseName())
                .shift(profile.getShift())
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
                .build();
    }
}
