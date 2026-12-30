package io.transportproject.Transport.controller;

import io.transportproject.Transport.config.ApiExceptionHandler;
import io.transportproject.Transport.config.SecurityConfig;
import io.transportproject.Transport.dto.response.CredentialVerificationResponse;
import io.transportproject.Transport.dto.response.DigitalCredentialResponse;
import io.transportproject.Transport.dto.response.DocumentRequirementStatusResponse;
import io.transportproject.Transport.dto.response.StudentCredentialStatusResponse;
import io.transportproject.Transport.entity.CredentialStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StudyShift;
import io.transportproject.Transport.service.DigitalCredentialService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DigitalCredentialController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class DigitalCredentialControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DigitalCredentialService service;

    @Test
    void getStudentCredentialStatusReturnsEligibilityBreakdown() throws Exception {
        StudentCredentialStatusResponse response = StudentCredentialStatusResponse.builder()
                .userId(1L)
                .eligible(false)
                .profileCompleted(true)
                .documentRequirements(List.of(
                        DocumentRequirementStatusResponse.builder()
                                .type(DocumentType.DECLARACAO_DA_INSTITUICAO)
                                .status("NAO_ENVIADO")
                                .build()
                ))
                .missingRequirements(List.of("Documento pendente: DECLARACAO_DA_INSTITUICAO"))
                .credential(null)
                .build();

        when(service.getStudentCredentialStatus(1L)).thenReturn(response);

        mockMvc.perform(get("/credentials/user/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.eligible").value(false))
                .andExpect(jsonPath("$.profileCompleted").value(true))
                .andExpect(jsonPath("$.documentRequirements[0].type").value("DECLARACAO_DA_INSTITUICAO"))
                .andExpect(jsonPath("$.missingRequirements[0]").value("Documento pendente: DECLARACAO_DA_INSTITUICAO"));
    }

    @Test
    void verifyByTokenReturnsDriverPayload() throws Exception {
        CredentialVerificationResponse response = CredentialVerificationResponse.builder()
                .valid(true)
                .status(CredentialStatus.ATIVA)
                .studentName("Ana Paula")
                .instituteName("IFRN")
                .courseName("Informática")
                .shift(StudyShift.MATUTINO)
                .validUntil(LocalDateTime.now().plusDays(100))
                .message("Carteirinha válida")
                .build();

        when(service.verifyByToken("tok-123")).thenReturn(response);

        mockMvc.perform(get("/credentials/verify/tok-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.studentName").value("Ana Paula"))
                .andExpect(jsonPath("$.instituteName").value("IFRN"))
                .andExpect(jsonPath("$.shift").value("MATUTINO"));
    }

    @Test
    void revokeAndRenewEndpointsWorkWithAndWithoutBody() throws Exception {
        DigitalCredentialResponse revoked = DigitalCredentialResponse.builder()
                .id(1L)
                .userId(1L)
                .qrCodeToken("tok-1")
                .status(CredentialStatus.REVOGADA)
                .revocationReason("Motivo admin")
                .build();

        DigitalCredentialResponse renewed = DigitalCredentialResponse.builder()
                .id(1L)
                .userId(1L)
                .qrCodeToken("tok-2")
                .status(CredentialStatus.ATIVA)
                .build();

        when(service.revoke(1L, "Motivo admin")).thenReturn(revoked);
        when(service.revoke(1L, null)).thenReturn(revoked);
        when(service.renew(eq(1L), any())).thenReturn(renewed);

        mockMvc.perform(put("/credentials/user/1/revoke")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"revocationReason\":\"Motivo admin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOGADA"));

        mockMvc.perform(put("/credentials/user/1/revoke"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/credentials/user/1/renew"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ATIVA"));

        mockMvc.perform(put("/credentials/user/1/renew")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"validUntil\":\"2020-01-01T00:00:00\"}"))
                .andExpect(status().isBadRequest());
    }
}
