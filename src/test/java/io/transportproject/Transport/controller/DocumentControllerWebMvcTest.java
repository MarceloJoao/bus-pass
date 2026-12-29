package io.transportproject.Transport.controller;

import io.transportproject.Transport.config.ApiExceptionHandler;
import io.transportproject.Transport.config.SecurityConfig;
import io.transportproject.Transport.dto.response.DocumentResponse;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.service.DocumentService;
import io.transportproject.Transport.service.storage.StoredDocumentResource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DocumentController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class DocumentControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DocumentService service;

    @Test
    void corsPreflightAllowsFrontendOrigin() throws Exception {
        mockMvc.perform(options("/documents/user/1/upload")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"));
    }

    @Test
    void uploadMultipartReturnsCreatedWithoutAuthOrCsrf() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "rg.pdf", "application/pdf", "%PDF".getBytes());
        DocumentResponse response = DocumentResponse.builder()
                .id(1L)
                .userId(1L)
                .fileName("rg.pdf")
                .filePath("http://localhost/documents/files/uuid.pdf")
                .status(DocumentStatus.PENDENTE)
                .type(DocumentType.RG)
                .build();

        when(service.upload(eq(1L), any(), eq("RG"), any())).thenReturn(response);

        mockMvc.perform(multipart("/documents/user/1/upload")
                        .file(file)
                        .param("type", "RG"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.type").value("RG"))
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void updateMultipartReturnsOkAndPendingStatusWithoutCsrf() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "outros.png", "image/png", new byte[]{1, 2});
        DocumentResponse response = DocumentResponse.builder()
                .id(7L)
                .userId(1L)
                .fileName("outros.png")
                .filePath("http://localhost/documents/files/uuid2.png")
                .status(DocumentStatus.PENDENTE)
                .type(DocumentType.OUTROS)
                .build();

        when(service.updateWithFile(eq(7L), any(), eq("OUTROS"), any())).thenReturn(response);

        mockMvc.perform(multipart(HttpMethod.PUT, "/documents/7")
                        .file(file)
                        .param("type", "OUTROS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.type").value("OUTROS"))
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void getByIdReturnsDocumentOrNotFoundJson() throws Exception {
        DocumentResponse response = DocumentResponse.builder()
                .id(7L)
                .userId(1L)
                .fileName("rg.pdf")
                .filePath("http://localhost/documents/files/uuid.pdf")
                .status(DocumentStatus.APROVADO)
                .type(DocumentType.RG)
                .build();

        when(service.findById(7L)).thenReturn(response);
        when(service.findById(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        mockMvc.perform(get("/documents/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.status").value("APROVADO"));

        mockMvc.perform(get("/documents/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Documento não encontrado"));
    }

    @Test
    void getFileServesInlinePdfBytes() throws Exception {
        byte[] pdfBytes = "%PDF-1.4 sample".getBytes();
        when(service.loadFile("sample.pdf"))
                .thenReturn(new StoredDocumentResource(
                        new ByteArrayResource(pdfBytes),
                        MediaType.APPLICATION_PDF,
                        "sample.pdf"
                ));

        mockMvc.perform(get("/documents/files/sample.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("inline")))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void rejectAcceptsOptionalReasonBodyAndRemainsBackwardCompatibleWithoutBody() throws Exception {
        DocumentResponse withReason = DocumentResponse.builder()
                .id(7L)
                .userId(1L)
                .fileName("rg.pdf")
                .filePath("http://localhost/documents/files/uuid.pdf")
                .status(DocumentStatus.REJEITADO)
                .type(DocumentType.RG)
                .rejectionReason("Documento ilegível")
                .build();

        DocumentResponse withoutReason = DocumentResponse.builder()
                .id(7L)
                .userId(1L)
                .fileName("rg.pdf")
                .filePath("http://localhost/documents/files/uuid.pdf")
                .status(DocumentStatus.REJEITADO)
                .type(DocumentType.RG)
                .build();

        when(service.reject(7L, "Documento ilegível")).thenReturn(withReason);
        when(service.reject(7L, null)).thenReturn(withoutReason);

        mockMvc.perform(put("/documents/7/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rejectionReason\":\"Documento ilegível\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJEITADO"))
                .andExpect(jsonPath("$.rejectionReason").value("Documento ilegível"));

        mockMvc.perform(put("/documents/7/reject"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJEITADO"));
    }
}
