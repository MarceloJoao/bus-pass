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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MunicipalReportServiceTest {

    @Mock
    private StudentProfileRepository profileRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DigitalCredentialRepository credentialRepository;

    @InjectMocks
    private MunicipalReportService service;

    @Test
    void getStudentsByShiftAlwaysReturnsAllThreeShiftsIncludingZeroCounts() {
        when(profileRepository.countStudentsByShift()).thenReturn(List.of(
                shiftProj(StudyShift.MATUTINO, 12L),
                shiftProj(StudyShift.NOTURNO, 5L)
        ));

        List<ShiftStudentCountResponse> result = service.getStudentsByShift();

        assertEquals(3, result.size());
        assertEquals(StudyShift.MATUTINO, result.get(0).getShift());
        assertEquals(12L, result.get(0).getStudentCount());
        assertEquals(StudyShift.VESPERTINO, result.get(1).getShift());
        assertEquals(0L, result.get(1).getStudentCount());
        assertEquals(StudyShift.NOTURNO, result.get(2).getShift());
        assertEquals(5L, result.get(2).getStudentCount());
    }

    @Test
    void getStudentsByInstituteAndBreakdownMapProjectionsAccurately() {
        when(profileRepository.countStudentsByInstitute()).thenReturn(List.of(
                instProj("IFRN", 20L),
                instProj("UFRN", 15L)
        ));
        when(profileRepository.countStudentsByInstituteAndShift()).thenReturn(List.of(
                instShiftProj("IFRN", StudyShift.MATUTINO, 12L),
                instShiftProj("IFRN", StudyShift.NOTURNO, 8L)
        ));

        List<InstituteStudentCountResponse> byInstitute = service.getStudentsByInstitute();
        assertEquals(2, byInstitute.size());
        assertEquals("IFRN", byInstitute.get(0).getInstituteName());
        assertEquals(20L, byInstitute.get(0).getStudentCount());

        List<InstituteShiftStudentCountResponse> breakdown = service.getStudentsByInstituteAndShift();
        assertEquals(2, breakdown.size());
        assertEquals(StudyShift.MATUTINO, breakdown.get(0).getShift());
        assertEquals(12L, breakdown.get(0).getStudentCount());
    }

    @Test
    void getDocumentReviewSummaryAggregatesStatusesAndDefaultsMissingToZero() {
        when(documentRepository.countDocumentsByStatus()).thenReturn(List.of(
                docProj(DocumentStatus.PENDENTE, 7L),
                docProj(DocumentStatus.APROVADO, 18L)
        ));

        DocumentReviewSummaryResponse summary = service.getDocumentReviewSummary();
        assertEquals(7L, summary.getPendente());
        assertEquals(18L, summary.getAprovado());
        assertEquals(0L, summary.getRejeitado());
        assertEquals(25L, summary.getTotal());
    }

    @Test
    void getCredentialSummaryCountsEffectiveExpiredSeparatelyAndDoesNotDoubleCountRevoked() {
        when(credentialRepository.countByStatusAndValidUntilAfter(eq(CredentialStatus.ATIVA), any(LocalDateTime.class)))
                .thenReturn(4L);
        when(credentialRepository.countByStatus(CredentialStatus.REVOGADA))
                .thenReturn(2L);
        when(credentialRepository.countEffectiveExpired(any(LocalDateTime.class)))
                .thenReturn(3L);

        CredentialSummaryResponse summary = service.getCredentialSummary();
        assertEquals(4L, summary.getAtiva());
        assertEquals(2L, summary.getRevogada());
        assertEquals(3L, summary.getExpirada());
        assertEquals(9L, summary.getTotal());
    }

    @Test
    void getOverviewCombinesAllMetrics() {
        when(profileRepository.count()).thenReturn(17L);
        when(profileRepository.countStudentsByInstitute()).thenReturn(List.of(instProj("IFRN", 17L)));
        when(profileRepository.countStudentsByShift()).thenReturn(List.of(shiftProj(StudyShift.MATUTINO, 17L)));
        when(profileRepository.countStudentsByInstituteAndShift()).thenReturn(List.of(instShiftProj("IFRN", StudyShift.MATUTINO, 17L)));
        when(documentRepository.countDocumentsByStatus()).thenReturn(List.of(docProj(DocumentStatus.APROVADO, 4L)));
        when(credentialRepository.countByStatusAndValidUntilAfter(eq(CredentialStatus.ATIVA), any())).thenReturn(1L);
        when(credentialRepository.countByStatus(CredentialStatus.REVOGADA)).thenReturn(0L);
        when(credentialRepository.countEffectiveExpired(any())).thenReturn(0L);

        MunicipalReportOverviewResponse overview = service.getOverview();
        assertEquals(17L, overview.getTotalStudentsWithProfile());
        assertEquals(1, overview.getStudentsByInstitute().size());
        assertEquals(3, overview.getStudentsByShift().size());
        assertEquals(4L, overview.getDocuments().getTotal());
        assertEquals(1L, overview.getCredentials().getAtiva());
    }

    private StudentProfileRepository.InstituteCountProjection instProj(String name, long count) {
        return new StudentProfileRepository.InstituteCountProjection() {
            @Override
            public String getInstituteName() {
                return name;
            }

            @Override
            public long getStudentCount() {
                return count;
            }
        };
    }

    private StudentProfileRepository.ShiftCountProjection shiftProj(StudyShift shift, long count) {
        return new StudentProfileRepository.ShiftCountProjection() {
            @Override
            public StudyShift getShift() {
                return shift;
            }

            @Override
            public long getStudentCount() {
                return count;
            }
        };
    }

    private StudentProfileRepository.InstituteShiftCountProjection instShiftProj(String name, StudyShift shift, long count) {
        return new StudentProfileRepository.InstituteShiftCountProjection() {
            @Override
            public String getInstituteName() {
                return name;
            }

            @Override
            public StudyShift getShift() {
                return shift;
            }

            @Override
            public long getStudentCount() {
                return count;
            }
        };
    }

    private DocumentRepository.DocumentStatusCountProjection docProj(DocumentStatus status, long total) {
        return new DocumentRepository.DocumentStatusCountProjection() {
            @Override
            public DocumentStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
