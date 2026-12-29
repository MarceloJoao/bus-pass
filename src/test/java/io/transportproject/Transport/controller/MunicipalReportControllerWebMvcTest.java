package io.transportproject.Transport.controller;

import io.transportproject.Transport.config.ApiExceptionHandler;
import io.transportproject.Transport.config.SecurityConfig;
import io.transportproject.Transport.dto.response.report.CredentialSummaryResponse;
import io.transportproject.Transport.dto.response.report.DocumentReviewSummaryResponse;
import io.transportproject.Transport.dto.response.report.InstituteShiftStudentCountResponse;
import io.transportproject.Transport.dto.response.report.InstituteStudentCountResponse;
import io.transportproject.Transport.dto.response.report.MunicipalReportOverviewResponse;
import io.transportproject.Transport.dto.response.report.ShiftStudentCountResponse;
import io.transportproject.Transport.entity.StudyShift;
import io.transportproject.Transport.service.MunicipalReportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MunicipalReportController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class MunicipalReportControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private MunicipalReportService service;

    @Test
    void reportEndpointsReturnExpectedPayloads() throws Exception {
        List<InstituteStudentCountResponse> byInst = List.of(
                InstituteStudentCountResponse.builder().instituteName("IFRN").studentCount(10L).build()
        );
        List<ShiftStudentCountResponse> byShift = List.of(
                ShiftStudentCountResponse.builder().shift(StudyShift.MATUTINO).studentCount(10L).build()
        );
        List<InstituteShiftStudentCountResponse> byInstShift = List.of(
                InstituteShiftStudentCountResponse.builder().instituteName("IFRN").shift(StudyShift.MATUTINO).studentCount(10L).build()
        );
        DocumentReviewSummaryResponse docs = DocumentReviewSummaryResponse.builder()
                .pendente(1L).aprovado(8L).rejeitado(1L).total(10L).build();
        CredentialSummaryResponse creds = CredentialSummaryResponse.builder()
                .ativa(5L).revogada(1L).expirada(2L).total(8L).build();
        MunicipalReportOverviewResponse overview = MunicipalReportOverviewResponse.builder()
                .totalStudentsWithProfile(10L)
                .studentsByInstitute(byInst)
                .studentsByShift(byShift)
                .studentsByInstituteAndShift(byInstShift)
                .documents(docs)
                .credentials(creds)
                .build();

        when(service.getOverview()).thenReturn(overview);
        when(service.getStudentsByInstitute()).thenReturn(byInst);
        when(service.getStudentsByShift()).thenReturn(byShift);
        when(service.getStudentsByInstituteAndShift()).thenReturn(byInstShift);
        when(service.getDocumentReviewSummary()).thenReturn(docs);
        when(service.getCredentialSummary()).thenReturn(creds);

        mockMvc.perform(get("/admin/reports/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalStudentsWithProfile").value(10))
                .andExpect(jsonPath("$.studentsByInstitute[0].instituteName").value("IFRN"))
                .andExpect(jsonPath("$.studentsByShift[0].shift").value("MATUTINO"))
                .andExpect(jsonPath("$.documents.aprovado").value(8))
                .andExpect(jsonPath("$.credentials.ativa").value(5));

        mockMvc.perform(get("/admin/reports/students/by-institute")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/students/by-shift")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/students/by-institute-and-shift")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/documents/summary")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/reports/credentials/summary")).andExpect(status().isOk());
    }
}
