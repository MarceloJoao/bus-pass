package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.UpsertStudentProfileRequest;
import io.transportproject.Transport.dto.response.StudentProfileResponse;
import io.transportproject.Transport.entity.StudentProfile;
import io.transportproject.Transport.entity.StudyShift;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.StudentProfileRepository;
import io.transportproject.Transport.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentProfileServiceTest {

    @Mock
    private StudentProfileRepository profileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DigitalCredentialService credentialService;

    @InjectMocks
    private StudentProfileService service;

    @Test
    void upsertCreatesNewProfileAndNormalizesWhitespace() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(profileRepository.save(any(StudentProfile.class))).thenAnswer(invocation -> {
            StudentProfile p = invocation.getArgument(0);
            p.setId(10L);
            return p;
        });

        UpsertStudentProfileRequest request = new UpsertStudentProfileRequest();
        request.setInstituteName("  IFRN   Campus Central  ");
        request.setCourseName("  Técnico em   Informática ");
        request.setShift(StudyShift.NOTURNO);

        StudentProfileResponse response = service.upsert(1L, request);

        ArgumentCaptor<StudentProfile> captor = ArgumentCaptor.forClass(StudentProfile.class);
        verify(profileRepository).save(captor.capture());

        assertEquals(10L, response.getId());
        assertEquals(1L, response.getUserId());
        assertEquals("IFRN Campus Central", response.getInstituteName());
        assertEquals("Técnico em Informática", response.getCourseName());
        assertEquals(StudyShift.NOTURNO, response.getShift());
        assertEquals(Set.of(StudyShift.NOTURNO), captor.getValue().getActiveShifts());
        verify(credentialService).evaluateAndSync(1L);
    }

    @Test
    void upsertUpdatesExistingProfileInPlaceWithoutCreatingDuplicate() {
        User user = new User();
        user.setId(1L);
        StudentProfile existing = new StudentProfile();
        existing.setId(5L);
        existing.setUser(user);
        existing.setInstituteName("Escola Estadual");
        existing.setCourseName("Ensino Médio");
        existing.setShift(StudyShift.MATUTINO);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(existing));
        when(profileRepository.save(any(StudentProfile.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UpsertStudentProfileRequest request = new UpsertStudentProfileRequest();
        request.setInstituteName("Escola Estadual");
        request.setCourseName("Ensino Médio");
        request.setShift(StudyShift.VESPERTINO);

        StudentProfileResponse response = service.upsert(1L, request);

        assertEquals(5L, response.getId());
        assertEquals(StudyShift.VESPERTINO, response.getShift());
    }

    @Test
    void upsertThrowsNotFoundWhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        UpsertStudentProfileRequest request = new UpsertStudentProfileRequest();
        request.setInstituteName("IFRN");
        request.setCourseName("Redes");
        request.setShift(StudyShift.MATUTINO);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.upsert(99L, request)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(profileRepository, never()).save(any());
    }

    @Test
    void findByUserIdReturnsProfileOrThrowsNotFound() {
        User user = new User();
        user.setId(1L);
        StudentProfile existing = new StudentProfile();
        existing.setId(5L);
        existing.setUser(user);
        existing.setInstituteName("SENAI");
        existing.setCourseName("Mecatrônica");
        existing.setShift(StudyShift.VESPERTINO);

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(existing));
        when(profileRepository.findByUserId(404L)).thenReturn(Optional.empty());

        StudentProfileResponse found = service.findByUserId(1L);
        assertEquals(5L, found.getId());
        assertEquals("SENAI", found.getInstituteName());

        ResponseStatusException missing = assertThrows(
                ResponseStatusException.class,
                () -> service.findByUserId(404L)
        );
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
    }
}
