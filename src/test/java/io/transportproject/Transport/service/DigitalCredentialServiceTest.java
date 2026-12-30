package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.response.CredentialVerificationResponse;
import io.transportproject.Transport.dto.response.DigitalCredentialResponse;
import io.transportproject.Transport.dto.response.StudentCredentialStatusResponse;
import io.transportproject.Transport.entity.CredentialStatus;
import io.transportproject.Transport.entity.DigitalCredential;
import io.transportproject.Transport.entity.Document;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StudentProfile;
import io.transportproject.Transport.entity.StudyShift;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.DigitalCredentialRepository;
import io.transportproject.Transport.repository.DocumentRepository;
import io.transportproject.Transport.repository.StudentProfileRepository;
import io.transportproject.Transport.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DigitalCredentialServiceTest {

    @Mock
    private DigitalCredentialRepository credentialRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private StudentProfileRepository profileRepository;
    @Mock
    private DocumentRepository documentRepository;

    private DigitalCredentialService service;

    @BeforeEach
    void setUp() {
        service = new DigitalCredentialService(
                credentialRepository,
                userRepository,
                profileRepository,
                documentRepository,
                180L
        );
    }

    private User sampleUser() {
        User user = new User();
        user.setId(1L);
        user.setName("Ana Paula");
        user.setEmail("ana@email.com");
        return user;
    }

    private StudentProfile sampleProfile(User user) {
        StudentProfile profile = new StudentProfile();
        profile.setId(1L);
        profile.setUser(user);
        profile.setInstituteName("IFRN Campus Central");
        profile.setCourseName("Informática");
        profile.setShift(StudyShift.MATUTINO);
        return profile;
    }

    private Document doc(long id, User user, DocumentType type, DocumentStatus status) {
        Document d = new Document();
        d.setId(id);
        d.setUser(user);
        d.setType(type);
        d.setStatus(status);
        d.setFileName(type.name().toLowerCase() + ".pdf");
        d.setFilePath("http://localhost:8080/documents/files/" + id + ".pdf");
        return d;
    }

    private List<Document> allRequiredApproved(User user) {
        return List.of(
                doc(1L, user, DocumentType.RG, DocumentStatus.APROVADO),
                doc(2L, user, DocumentType.COMPROVANTE_RESIDENCIA, DocumentStatus.APROVADO),
                doc(3L, user, DocumentType.DECLARACAO_DA_INSTITUICAO, DocumentStatus.APROVADO)
        );
    }

    @Test
    void evaluateAndSyncIssuesActiveCredentialWhenProfileAndThreeRequiredDocsApprovedEvenIfOutrosIsRejected() {
        User user = sampleUser();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(List.of(
                doc(1L, user, DocumentType.RG, DocumentStatus.APROVADO),
                doc(2L, user, DocumentType.COMPROVANTE_RESIDENCIA, DocumentStatus.APROVADO),
                doc(3L, user, DocumentType.DECLARACAO_DA_INSTITUICAO, DocumentStatus.APROVADO),
                doc(4L, user, DocumentType.OUTROS, DocumentStatus.REJEITADO)
        ));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(credentialRepository.save(any(DigitalCredential.class))).thenAnswer(inv -> inv.getArgument(0));

        service.evaluateAndSync(1L);

        ArgumentCaptor<DigitalCredential> captor = ArgumentCaptor.forClass(DigitalCredential.class);
        verify(credentialRepository).save(captor.capture());
        DigitalCredential saved = captor.getValue();

        assertEquals(CredentialStatus.ATIVA, saved.getStatus());
        assertFalse(saved.isManuallyRevoked());
        assertNotNull(saved.getQrCodeToken());
        assertFalse(saved.getQrCodeToken().isBlank());
        assertTrue(saved.getValidUntil().isAfter(LocalDateTime.now().plusDays(179)));
    }

    @Test
    void evaluateAndSyncDoesNotIssueWhenOnlyTwoOfThreeRequiredDocsApproved() {
        User user = sampleUser();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(List.of(
                doc(1L, user, DocumentType.RG, DocumentStatus.APROVADO),
                doc(2L, user, DocumentType.COMPROVANTE_RESIDENCIA, DocumentStatus.APROVADO),
                doc(4L, user, DocumentType.OUTROS, DocumentStatus.APROVADO)
        ));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.empty());

        service.evaluateAndSync(1L);
        verify(credentialRepository, never()).save(any());

        StudentCredentialStatusResponse status = service.getStudentCredentialStatus(1L);
        assertFalse(status.isEligible());
        assertTrue(status.isProfileCompleted());
        assertNull(status.getCredential());
        assertTrue(status.getDocumentRequirements().stream()
                .anyMatch(r -> r.getType() == DocumentType.DECLARACAO_DA_INSTITUICAO && "NAO_ENVIADO".equals(r.getStatus())));
    }

    @Test
    void evaluateAndSyncUsesLatestDocumentPerTypeSoNewerRejectedInvalidatesOldApproved() {
        User user = sampleUser();
        DigitalCredential active = new DigitalCredential();
        active.setId(50L);
        active.setUser(user);
        active.setQrCodeToken("tok-1");
        active.setStatus(CredentialStatus.ATIVA);
        active.setIssuedAt(LocalDateTime.now().minusDays(10));
        active.setValidUntil(LocalDateTime.now().plusDays(170));
        active.setManuallyRevoked(false);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(List.of(
                doc(1L, user, DocumentType.RG, DocumentStatus.APROVADO),
                doc(5L, user, DocumentType.RG, DocumentStatus.REJEITADO),
                doc(2L, user, DocumentType.COMPROVANTE_RESIDENCIA, DocumentStatus.APROVADO),
                doc(3L, user, DocumentType.DECLARACAO_DA_INSTITUICAO, DocumentStatus.APROVADO)
        ));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(active));
        when(credentialRepository.save(any(DigitalCredential.class))).thenAnswer(inv -> inv.getArgument(0));

        service.evaluateAndSync(1L);

        assertEquals(CredentialStatus.REVOGADA, active.getStatus());
        assertFalse(active.isManuallyRevoked());
        assertEquals("Documentação pendente de regularização", active.getRevocationReason());
        verify(credentialRepository).save(active);
    }

    @Test
    void evaluateAndSyncAutoReactivatesNonManuallyRevokedCredentialWhenEligibleAgain() {
        User user = sampleUser();
        DigitalCredential revoked = new DigitalCredential();
        revoked.setId(50L);
        revoked.setUser(user);
        revoked.setQrCodeToken("tok-1");
        revoked.setStatus(CredentialStatus.REVOGADA);
        revoked.setIssuedAt(LocalDateTime.now().minusDays(10));
        revoked.setValidUntil(LocalDateTime.now().plusDays(170));
        revoked.setManuallyRevoked(false);
        revoked.setRevocationReason("Documentação pendente de regularização");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(allRequiredApproved(user));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(revoked));
        when(credentialRepository.save(any(DigitalCredential.class))).thenAnswer(inv -> inv.getArgument(0));

        service.evaluateAndSync(1L);

        assertEquals(CredentialStatus.ATIVA, revoked.getStatus());
        assertNull(revoked.getRevocationReason());
        verify(credentialRepository).save(revoked);
    }

    @Test
    void evaluateAndSyncDoesNotAutoReactivateManuallyRevokedCredential() {
        User user = sampleUser();
        DigitalCredential manuallyRevoked = new DigitalCredential();
        manuallyRevoked.setId(50L);
        manuallyRevoked.setUser(user);
        manuallyRevoked.setQrCodeToken("tok-1");
        manuallyRevoked.setStatus(CredentialStatus.REVOGADA);
        manuallyRevoked.setIssuedAt(LocalDateTime.now().minusDays(10));
        manuallyRevoked.setValidUntil(LocalDateTime.now().plusDays(170));
        manuallyRevoked.setManuallyRevoked(true);
        manuallyRevoked.setRevocationReason("Uso indevido");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(allRequiredApproved(user));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(manuallyRevoked));

        service.evaluateAndSync(1L);

        assertEquals(CredentialStatus.REVOGADA, manuallyRevoked.getStatus());
        verify(credentialRepository, never()).save(any());
    }

    @Test
    void getStudentCredentialStatusReportsExpiredWhenActiveCredentialPastValidUntil() {
        User user = sampleUser();
        DigitalCredential expiredActive = new DigitalCredential();
        expiredActive.setId(51L);
        expiredActive.setUser(user);
        expiredActive.setQrCodeToken("tok-old");
        expiredActive.setStatus(CredentialStatus.ATIVA);
        expiredActive.setIssuedAt(LocalDateTime.now().minusDays(200));
        expiredActive.setValidUntil(LocalDateTime.now().minusDays(1));

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(allRequiredApproved(user));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(expiredActive));

        StudentCredentialStatusResponse status = service.getStudentCredentialStatus(1L);
        assertNotNull(status.getCredential());
        assertEquals(CredentialStatus.EXPIRADA, status.getCredential().getStatus());
    }

    @Test
    void evaluateAndSyncMarksExpiredActiveAsExpiredAndDoesNotAutoRenewExpiredRevoked() {
        User user = sampleUser();
        DigitalCredential expiredActive = new DigitalCredential();
        expiredActive.setId(52L);
        expiredActive.setUser(user);
        expiredActive.setQrCodeToken("tok-exp-1");
        expiredActive.setStatus(CredentialStatus.ATIVA);
        expiredActive.setIssuedAt(LocalDateTime.now().minusDays(200));
        expiredActive.setValidUntil(LocalDateTime.now().minusDays(1));
        expiredActive.setManuallyRevoked(false);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(documentRepository.findByUserId(1L)).thenReturn(List.of());
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(expiredActive));
        when(credentialRepository.save(any(DigitalCredential.class))).thenAnswer(inv -> inv.getArgument(0));

        service.evaluateAndSync(1L);

        assertEquals(CredentialStatus.EXPIRADA, expiredActive.getStatus());
        assertFalse(expiredActive.isManuallyRevoked());

        DigitalCredential expiredRevoked = new DigitalCredential();
        expiredRevoked.setId(53L);
        expiredRevoked.setUser(user);
        expiredRevoked.setQrCodeToken("tok-exp-2");
        expiredRevoked.setStatus(CredentialStatus.REVOGADA);
        expiredRevoked.setIssuedAt(LocalDateTime.now().minusDays(200));
        expiredRevoked.setValidUntil(LocalDateTime.now().minusDays(2));
        expiredRevoked.setManuallyRevoked(false);
        expiredRevoked.setRevocationReason("Documentação pendente de regularização");

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(allRequiredApproved(user));
        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(expiredRevoked));

        service.evaluateAndSync(1L);

        assertEquals(CredentialStatus.EXPIRADA, expiredRevoked.getStatus());
        assertTrue(expiredRevoked.getValidUntil().isBefore(LocalDateTime.now()));
    }

    @Test
    void verifyByTokenReturnsValidTrueWithStudentDetailsWhenActiveAndNotExpired() {
        User user = sampleUser();
        StudentProfile profile = sampleProfile(user);
        DigitalCredential credential = new DigitalCredential();
        credential.setId(50L);
        credential.setUser(user);
        credential.setQrCodeToken("tok-valid");
        credential.setStatus(CredentialStatus.ATIVA);
        credential.setIssuedAt(LocalDateTime.now().minusDays(1));
        credential.setValidUntil(LocalDateTime.now().plusDays(90));

        when(credentialRepository.findByQrCodeToken("tok-valid")).thenReturn(Optional.of(credential));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));

        CredentialVerificationResponse response = service.verifyByToken("tok-valid");

        assertTrue(response.isValid());
        assertEquals(CredentialStatus.ATIVA, response.getStatus());
        assertEquals("Ana Paula", response.getStudentName());
        assertEquals("IFRN Campus Central", response.getInstituteName());
        assertEquals("Informática", response.getCourseName());
        assertEquals(StudyShift.MATUTINO, response.getShift());
    }

    @Test
    void verifyByTokenMarksExpiredAndReturnsValidFalseWhenValidUntilInPast() {
        User user = sampleUser();
        StudentProfile profile = sampleProfile(user);
        DigitalCredential credential = new DigitalCredential();
        credential.setId(50L);
        credential.setUser(user);
        credential.setQrCodeToken("tok-expired");
        credential.setStatus(CredentialStatus.ATIVA);
        credential.setIssuedAt(LocalDateTime.now().minusDays(200));
        credential.setValidUntil(LocalDateTime.now().minusMinutes(1));

        when(credentialRepository.findByQrCodeToken("tok-expired")).thenReturn(Optional.of(credential));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(profile));
        when(credentialRepository.save(any(DigitalCredential.class))).thenAnswer(inv -> inv.getArgument(0));

        CredentialVerificationResponse response = service.verifyByToken("tok-expired");

        assertFalse(response.isValid());
        assertEquals(CredentialStatus.EXPIRADA, response.getStatus());
        assertEquals(CredentialStatus.EXPIRADA, credential.getStatus());
        verify(credentialRepository).save(credential);
    }

    @Test
    void verifyByTokenThrowsNotFoundForUnknownToken() {
        when(credentialRepository.findByQrCodeToken("unknown")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.verifyByToken("unknown")
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void revokeSetsManuallyRevokedAndRenewRotatesTokenWhenEligibleOrThrowsConflict() {
        User user = sampleUser();
        DigitalCredential credential = new DigitalCredential();
        credential.setId(50L);
        credential.setUser(user);
        credential.setQrCodeToken("old-token");
        credential.setStatus(CredentialStatus.ATIVA);
        credential.setIssuedAt(LocalDateTime.now().minusDays(1));
        credential.setValidUntil(LocalDateTime.now().plusDays(100));

        when(credentialRepository.findByUserId(1L)).thenReturn(Optional.of(credential));
        when(credentialRepository.save(any(DigitalCredential.class))).thenAnswer(inv -> inv.getArgument(0));

        DigitalCredentialResponse revoked = service.revoke(1L, "Solicitação administrativa");
        assertEquals(CredentialStatus.REVOGADA, revoked.getStatus());
        assertTrue(credential.isManuallyRevoked());
        assertEquals("Solicitação administrativa", revoked.getRevocationReason());

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(profileRepository.findByUserId(1L)).thenReturn(Optional.of(sampleProfile(user)));
        when(documentRepository.findByUserId(1L)).thenReturn(allRequiredApproved(user));

        DigitalCredentialResponse renewed = service.renew(1L, null);
        assertEquals(CredentialStatus.ATIVA, renewed.getStatus());
        assertFalse(credential.isManuallyRevoked());
        assertNull(renewed.getRevocationReason());
        assertNotEquals("old-token", renewed.getQrCodeToken());

        when(profileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        ResponseStatusException conflict = assertThrows(
                ResponseStatusException.class,
                () -> service.renew(1L, null)
        );
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
    }
}
