package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.response.DocumentResponse;
import io.transportproject.Transport.entity.Document;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.DocumentRepository;
import io.transportproject.Transport.repository.UserRepository;
import io.transportproject.Transport.service.storage.DocumentStorageService;
import io.transportproject.Transport.service.storage.StoredDocumentFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private DocumentStorageService storageService;

    @InjectMocks
    private DocumentService documentService;

    @Test
    void documentTypeFromValueAcceptsEnumNamesAndPortugueseLabels() {
        assertEquals(DocumentType.RG, DocumentType.fromValue("RG"));
        assertEquals(DocumentType.RG, DocumentType.fromValue("RG ou CPF"));
        assertEquals(DocumentType.COMPROVANTE_RESIDENCIA, DocumentType.fromValue("COMPROVANTE_RESIDENCIA"));
        assertEquals(DocumentType.COMPROVANTE_RESIDENCIA, DocumentType.fromValue("Comprovante de residência"));
        assertEquals(DocumentType.COMPROVANTE_RESIDENCIA, DocumentType.fromValue("Comprovante de residencia"));
        assertEquals(DocumentType.DECLARACAO_DA_INSTITUICAO, DocumentType.fromValue("DECLARACAO_DA_INSTITUICAO"));
        assertEquals(DocumentType.DECLARACAO_DA_INSTITUICAO, DocumentType.fromValue("Declaração de vínculo"));
        assertEquals(DocumentType.DECLARACAO_DA_INSTITUICAO, DocumentType.fromValue("Declaracao de vinculo"));
        assertEquals(DocumentType.OUTROS, DocumentType.fromValue("OUTROS"));
        assertEquals(DocumentType.OUTROS, DocumentType.fromValue("Outros"));

        for (String bad : new String[]{null, "", "   ", "INVALIDO"}) {
            ResponseStatusException ex = assertThrows(
                    ResponseStatusException.class,
                    () -> DocumentType.fromValue(bad)
            );
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
    }

    @Test
    void uploadStoresFileAndSavesPendingDocument() {
        User user = new User();
        user.setId(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        MockMultipartFile file = new MockMultipartFile("file", "outro.png", "image/png", new byte[]{1, 2, 3});
        when(storageService.store(file, 1L, DocumentType.OUTROS))
                .thenReturn(new StoredDocumentFile("outro.png", "uuid-1.png", "image/png", 3));

        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> {
            Document doc = invocation.getArgument(0);
            doc.setId(10L);
            return doc;
        });

        DocumentResponse response = documentService.upload(1L, file, "Outros", "http://localhost:8080");

        assertEquals(10L, response.getId());
        assertEquals(1L, response.getUserId());
        assertEquals(DocumentType.OUTROS, response.getType());
        assertEquals(DocumentStatus.PENDENTE, response.getStatus());
        assertEquals("outro.png", response.getFileName());
        assertEquals("http://localhost:8080/documents/files/uuid-1.png", response.getFilePath());
    }

    @Test
    void uploadThrowsNotFoundWhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        MockMultipartFile file = new MockMultipartFile("file", "rg.pdf", "application/pdf", new byte[]{1});

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> documentService.upload(99L, file, "RG", "http://localhost:8080")
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(storageService);
    }

    @Test
    void findByIdReturnsDocumentOrThrowsNotFound() {
        User user = new User();
        user.setId(1L);
        Document doc = new Document();
        doc.setId(7L);
        doc.setUser(user);
        doc.setType(DocumentType.RG);
        doc.setFileName("rg.pdf");
        doc.setFilePath("http://localhost:8080/documents/files/rg.pdf");
        doc.setStatus(DocumentStatus.APROVADO);

        when(documentRepository.findById(7L)).thenReturn(Optional.of(doc));
        when(documentRepository.findById(404L)).thenReturn(Optional.empty());

        DocumentResponse found = documentService.findById(7L);
        assertEquals(7L, found.getId());
        assertEquals(DocumentStatus.APROVADO, found.getStatus());

        ResponseStatusException missing = assertThrows(
                ResponseStatusException.class,
                () -> documentService.findById(404L)
        );
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
    }

    @Test
    void updateWithFileReplacesOldFileAndResetsStatusToPending() {
        User user = new User();
        user.setId(1L);
        Document existing = new Document();
        existing.setId(7L);
        existing.setUser(user);
        existing.setType(DocumentType.RG);
        existing.setFileName("old.pdf");
        existing.setFilePath("http://localhost:8080/documents/files/old-uuid.pdf");
        existing.setStatus(DocumentStatus.REJEITADO);

        MockMultipartFile newFile = new MockMultipartFile("file", "new.pdf", "application/pdf", new byte[]{9, 8});
        when(documentRepository.findById(7L)).thenReturn(Optional.of(existing));
        when(storageService.store(newFile, 1L, DocumentType.COMPROVANTE_RESIDENCIA))
                .thenReturn(new StoredDocumentFile("new.pdf", "new-uuid.pdf", "application/pdf", 2));
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse updated = documentService.updateWithFile(
                7L,
                newFile,
                "COMPROVANTE_RESIDENCIA",
                "http://localhost:8080"
        );

        verify(storageService).deleteByFilePath("http://localhost:8080/documents/files/old-uuid.pdf");
        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository).save(captor.capture());

        assertEquals(DocumentStatus.PENDENTE, updated.getStatus());
        assertEquals(DocumentType.COMPROVANTE_RESIDENCIA, updated.getType());
        assertEquals("new.pdf", updated.getFileName());
        assertEquals("http://localhost:8080/documents/files/new-uuid.pdf", updated.getFilePath());
        assertEquals(DocumentStatus.PENDENTE, captor.getValue().getStatus());
    }

    @Test
    void deleteRemovesEntityAndStoredFile() {
        User user = new User();
        user.setId(1L);
        Document existing = new Document();
        existing.setId(5L);
        existing.setUser(user);
        existing.setType(DocumentType.RG);
        existing.setFileName("rg.pdf");
        existing.setFilePath("http://localhost:8080/documents/files/rg-uuid.pdf");
        existing.setStatus(DocumentStatus.PENDENTE);

        when(documentRepository.findById(5L)).thenReturn(Optional.of(existing));

        DocumentResponse deleted = documentService.delete(5L);
        assertEquals(5L, deleted.getId());
        verify(documentRepository).delete(existing);
        verify(storageService).deleteByFilePath("http://localhost:8080/documents/files/rg-uuid.pdf");
    }
}
