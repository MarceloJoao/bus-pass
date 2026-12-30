package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.response.report.CredentialSummaryResponse;
import io.transportproject.Transport.dto.response.report.DocumentReviewSummaryResponse;
import io.transportproject.Transport.dto.response.report.InstituteShiftStudentCountResponse;
import io.transportproject.Transport.dto.response.report.InstituteStudentCountResponse;
import io.transportproject.Transport.dto.response.report.MunicipalReportOverviewResponse;
import io.transportproject.Transport.dto.response.report.ShiftStudentCountResponse;
import io.transportproject.Transport.entity.CredentialStatus;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.StudyShift;
import io.transportproject.Transport.repository.DigitalCredentialRepository;
import io.transportproject.Transport.repository.DocumentRepository;
import io.transportproject.Transport.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MunicipalReportService {

    private final StudentProfileRepository profileRepository;
    private final DocumentRepository documentRepository;
    private final DigitalCredentialRepository credentialRepository;

    public MunicipalReportOverviewResponse getOverview() {
        return MunicipalReportOverviewResponse.builder()
                .totalStudentsWithProfile(profileRepository.count())
                .studentsByInstitute(getStudentsByInstitute())
                .studentsByShift(getStudentsByShift())
                .studentsByInstituteAndShift(getStudentsByInstituteAndShift())
                .documents(getDocumentReviewSummary())
                .credentials(getCredentialSummary())
                .build();
    }

    public List<InstituteStudentCountResponse> getStudentsByInstitute() {
        return profileRepository.countStudentsByInstitute()
                .stream()
                .map(proj -> InstituteStudentCountResponse.builder()
                        .instituteName(proj.getInstituteName())
                        .studentCount(proj.getStudentCount())
                        .build())
                .toList();
    }

    public List<ShiftStudentCountResponse> getStudentsByShift() {
        Map<StudyShift, Long> counts = new EnumMap<>(StudyShift.class);
        for (StudyShift shift : StudyShift.values()) {
            counts.put(shift, 0L);
        }

        for (StudentProfileRepository.ShiftCountProjection proj : profileRepository.countStudentsByShift()) {
            if (proj.getShift() != null) {
                counts.put(proj.getShift(), proj.getStudentCount());
            }
        }

        return counts.entrySet()
                .stream()
                .map(entry -> ShiftStudentCountResponse.builder()
                        .shift(entry.getKey())
                        .studentCount(entry.getValue())
                        .build())
                .toList();
    }

    public List<InstituteShiftStudentCountResponse> getStudentsByInstituteAndShift() {
        return profileRepository.countStudentsByInstituteAndShift()
                .stream()
                .map(proj -> InstituteShiftStudentCountResponse.builder()
                        .instituteName(proj.getInstituteName())
                        .shift(proj.getShift())
                        .studentCount(proj.getStudentCount())
                        .build())
                .toList();
    }

    public DocumentReviewSummaryResponse getDocumentReviewSummary() {
        long pendente = 0L;
        long aprovado = 0L;
        long rejeitado = 0L;

        for (DocumentRepository.DocumentStatusCountProjection proj : documentRepository.countDocumentsByStatus()) {
            if (proj.getStatus() == DocumentStatus.PENDENTE) {
                pendente = proj.getTotal();
            } else if (proj.getStatus() == DocumentStatus.APROVADO) {
                aprovado = proj.getTotal();
            } else if (proj.getStatus() == DocumentStatus.REJEITADO) {
                rejeitado = proj.getTotal();
            }
        }

        return DocumentReviewSummaryResponse.builder()
                .pendente(pendente)
                .aprovado(aprovado)
                .rejeitado(rejeitado)
                .total(pendente + aprovado + rejeitado)
                .build();
    }

    public CredentialSummaryResponse getCredentialSummary() {
        LocalDateTime now = LocalDateTime.now();
        long ativa = credentialRepository.countByStatusAndValidUntilAfter(CredentialStatus.ATIVA, now);
        long revogada = credentialRepository.countByStatus(CredentialStatus.REVOGADA);
        long expirada = credentialRepository.countEffectiveExpired(now);

        return CredentialSummaryResponse.builder()
                .ativa(ativa)
                .revogada(revogada)
                .expirada(expirada)
                .total(ativa + revogada + expirada)
                .build();
    }
}
