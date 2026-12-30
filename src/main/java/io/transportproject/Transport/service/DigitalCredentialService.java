package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.response.CredentialVerificationResponse;
import io.transportproject.Transport.dto.response.DigitalCredentialResponse;
import io.transportproject.Transport.dto.response.DocumentRequirementStatusResponse;
import io.transportproject.Transport.dto.response.StudentCredentialStatusResponse;
import io.transportproject.Transport.entity.CredentialStatus;
import io.transportproject.Transport.entity.DigitalCredential;
import io.transportproject.Transport.entity.Document;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StudentProfile;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.DigitalCredentialRepository;
import io.transportproject.Transport.repository.DocumentRepository;
import io.transportproject.Transport.repository.StudentProfileRepository;
import io.transportproject.Transport.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class DigitalCredentialService {

    private static final String AUTO_REVOCATION_REASON = "Documentação pendente de regularização";

    private final DigitalCredentialRepository credentialRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository profileRepository;
    private final DocumentRepository documentRepository;
    private final long defaultValidityDays;

    public DigitalCredentialService(
            DigitalCredentialRepository credentialRepository,
            UserRepository userRepository,
            StudentProfileRepository profileRepository,
            DocumentRepository documentRepository,
            @Value("${app.credential.default-validity-days:180}") long defaultValidityDays
    ) {
        this.credentialRepository = credentialRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.documentRepository = documentRepository;
        this.defaultValidityDays = defaultValidityDays;
    }

    @Transactional
    public void evaluateAndSync(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        EligibilityEvaluation evaluation = evaluateEligibility(userId);
        Optional<DigitalCredential> existingOpt = credentialRepository.findByUserId(userId);
        LocalDateTime now = LocalDateTime.now();

        if (existingOpt.isPresent()) {
            DigitalCredential existing = existingOpt.get();
            if (existing.getStatus() == CredentialStatus.ATIVA
                    && existing.getValidUntil() != null
                    && !existing.getValidUntil().isAfter(now)) {
                existing.setStatus(CredentialStatus.EXPIRADA);
                credentialRepository.save(existing);
                return;
            }
        }

        if (evaluation.eligible()) {
            if (existingOpt.isEmpty()) {
                DigitalCredential credential = new DigitalCredential();
                credential.setUser(user);
                credential.setQrCodeToken(UUID.randomUUID().toString());
                credential.setStatus(CredentialStatus.ATIVA);
                credential.setIssuedAt(now);
                credential.setValidUntil(now.plusDays(defaultValidityDays));
                credential.setManuallyRevoked(false);
                credential.setRevocationReason(null);
                credentialRepository.save(credential);
                return;
            }

            DigitalCredential existing = existingOpt.get();
            if (existing.getStatus() == CredentialStatus.REVOGADA && !existing.isManuallyRevoked()) {
                if (existing.getValidUntil() == null || !existing.getValidUntil().isAfter(now)) {
                    existing.setStatus(CredentialStatus.EXPIRADA);
                } else {
                    existing.setStatus(CredentialStatus.ATIVA);
                    existing.setRevocationReason(null);
                }
                credentialRepository.save(existing);
            }
            return;
        }

        if (existingOpt.isPresent()) {
            DigitalCredential existing = existingOpt.get();
            if (existing.getStatus() == CredentialStatus.ATIVA) {
                existing.setStatus(CredentialStatus.REVOGADA);
                existing.setManuallyRevoked(false);
                existing.setRevocationReason(AUTO_REVOCATION_REASON);
                credentialRepository.save(existing);
            }
        }
    }

    @Transactional(readOnly = true)
    public StudentCredentialStatusResponse getStudentCredentialStatus(Long userId) {
        if (userRepository.findById(userId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado");
        }

        EligibilityEvaluation evaluation = evaluateEligibility(userId);
        DigitalCredentialResponse credentialResponse = credentialRepository.findByUserId(userId)
                .map(this::mapCredential)
                .orElse(null);

        return StudentCredentialStatusResponse.builder()
                .userId(userId)
                .eligible(evaluation.eligible())
                .profileCompleted(evaluation.profileCompleted())
                .documentRequirements(evaluation.documentRequirements())
                .missingRequirements(evaluation.missingRequirements())
                .credential(credentialResponse)
                .build();
    }

    @Transactional
    public CredentialVerificationResponse verifyByToken(String token) {
        DigitalCredential credential = credentialRepository.findByQrCodeToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteirinha não encontrada"));

        LocalDateTime now = LocalDateTime.now();
        if (credential.getStatus() == CredentialStatus.ATIVA && !credential.getValidUntil().isAfter(now)) {
            credential.setStatus(CredentialStatus.EXPIRADA);
            credentialRepository.save(credential);
        }

        User user = credential.getUser();
        StudentProfile profile = profileRepository.findByUserId(user.getId()).orElse(null);

        boolean valid = credential.getStatus() == CredentialStatus.ATIVA && credential.getValidUntil().isAfter(now);
        String message = switch (credential.getStatus()) {
            case ATIVA -> "Carteirinha válida";
            case EXPIRADA -> "Carteirinha expirada";
            case REVOGADA -> credential.getRevocationReason() != null
                    ? "Carteirinha revogada: " + credential.getRevocationReason()
                    : "Carteirinha revogada";
        };

        return CredentialVerificationResponse.builder()
                .valid(valid)
                .status(credential.getStatus())
                .studentName(user.getName())
                .instituteName(profile != null ? profile.getInstituteName() : null)
                .courseName(profile != null ? profile.getCourseName() : null)
                .shift(profile != null ? profile.getShift() : null)
                .validUntil(credential.getValidUntil())
                .message(message)
                .build();
    }

    @Transactional
    public DigitalCredentialResponse revoke(Long userId, String revocationReason) {
        DigitalCredential credential = credentialRepository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Carteirinha não encontrada"));

        credential.setStatus(CredentialStatus.REVOGADA);
        credential.setManuallyRevoked(true);
        credential.setRevocationReason(normalizeOptional(revocationReason));

        return mapCredential(credentialRepository.save(credential));
    }

    @Transactional
    public DigitalCredentialResponse renew(Long userId, LocalDateTime customValidUntil) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        EligibilityEvaluation evaluation = evaluateEligibility(userId);
        if (!evaluation.eligible()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Estudante não atende aos requisitos obrigatórios para emissão ou renovação da carteirinha"
            );
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime newValidUntil = customValidUntil != null ? customValidUntil : now.plusDays(defaultValidityDays);
        if (!newValidUntil.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A data de validade deve ser futura");
        }

        DigitalCredential credential = credentialRepository.findByUserId(userId)
                .orElseGet(() -> {
                    DigitalCredential created = new DigitalCredential();
                    created.setUser(user);
                    return created;
                });

        credential.setQrCodeToken(UUID.randomUUID().toString());
        credential.setStatus(CredentialStatus.ATIVA);
        credential.setIssuedAt(now);
        credential.setValidUntil(newValidUntil);
        credential.setManuallyRevoked(false);
        credential.setRevocationReason(null);

        return mapCredential(credentialRepository.save(credential));
    }

    private EligibilityEvaluation evaluateEligibility(Long userId) {
        boolean profileCompleted = profileRepository.findByUserId(userId).isPresent();
        List<Document> userDocs = documentRepository.findByUserId(userId);

        Map<DocumentType, Document> latestByType = new EnumMap<>(DocumentType.class);
        for (Document doc : userDocs) {
            if (doc.getType() == null) {
                continue;
            }
            Document currentBest = latestByType.get(doc.getType());
            if (currentBest == null || compareDocumentRecency(doc, currentBest) > 0) {
                latestByType.put(doc.getType(), doc);
            }
        }

        List<DocumentRequirementStatusResponse> requirements = new ArrayList<>();
        List<String> missing = new ArrayList<>();

        if (!profileCompleted) {
            missing.add("Perfil estudantil não preenchido");
        }

        boolean allDocsApproved = true;
        for (DocumentType requiredType : DocumentType.requiredTypes()) {
            Document latest = latestByType.get(requiredType);
            if (latest == null) {
                allDocsApproved = false;
                requirements.add(DocumentRequirementStatusResponse.builder()
                        .type(requiredType)
                        .status("NAO_ENVIADO")
                        .build());
                missing.add("Documento pendente: " + requiredType.name());
            } else {
                requirements.add(DocumentRequirementStatusResponse.builder()
                        .type(requiredType)
                        .status(latest.getStatus().name())
                        .rejectionReason(latest.getRejectionReason())
                        .build());
                if (latest.getStatus() != DocumentStatus.APROVADO) {
                    allDocsApproved = false;
                    missing.add("Documento " + requiredType.name() + " com status " + latest.getStatus().name());
                }
            }
        }

        return new EligibilityEvaluation(
                profileCompleted && allDocsApproved,
                profileCompleted,
                requirements,
                missing
        );
    }

    private int compareDocumentRecency(Document a, Document b) {
        Long idA = a.getId() != null ? a.getId() : 0L;
        Long idB = b.getId() != null ? b.getId() : 0L;
        return Comparator.<Long>naturalOrder().compare(idA, idB);
    }

    private String normalizeOptional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    private DigitalCredentialResponse mapCredential(DigitalCredential credential) {
        CredentialStatus effectiveStatus = credential.getStatus();
        if (effectiveStatus == CredentialStatus.ATIVA
                && credential.getValidUntil() != null
                && !credential.getValidUntil().isAfter(LocalDateTime.now())) {
            effectiveStatus = CredentialStatus.EXPIRADA;
        }

        return DigitalCredentialResponse.builder()
                .id(credential.getId())
                .userId(credential.getUser().getId())
                .qrCodeToken(credential.getQrCodeToken())
                .status(effectiveStatus)
                .issuedAt(credential.getIssuedAt())
                .validUntil(credential.getValidUntil())
                .revocationReason(credential.getRevocationReason())
                .build();
    }

    private record EligibilityEvaluation(
            boolean eligible,
            boolean profileCompleted,
            List<DocumentRequirementStatusResponse> documentRequirements,
            List<String> missingRequirements
    ) {
    }
}
