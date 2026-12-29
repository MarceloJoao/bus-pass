package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateDocumentRequest;
import io.transportproject.Transport.dto.response.DocumentResponse;
import io.transportproject.Transport.entity.Document;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StorageProvider;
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
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
    @Mock
    private DigitalCredentialService credentialService;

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
        when(storageService.resolvePublicUrl("uuid-1.png", "http://localhost:8080"))
                .thenReturn("http://localhost:8080/documents/files/uuid-1.png");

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
        when(storageService.resolvePublicUrl("new-uuid.pdf", "http://localhost:8080"))
                .thenReturn("http://localhost:8080/documents/files/new-uuid.pdf");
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

    @Test
    void requiredTypesContainsOnlyTheThreeMandatoryDocumentTypes() {
        assertEquals(
                java.util.EnumSet.of(
                        DocumentType.RG,
                        DocumentType.COMPROVANTE_RESIDENCIA,
                        DocumentType.DECLARACAO_DA_INSTITUICAO
                ),
                DocumentType.requiredTypes()
        );
        assertFalse(DocumentType.requiredTypes().contains(DocumentType.OUTROS));
    }

    @Test
    void rejectStoresNormalizedReasonAndApproveClearsIt() {
        User user = new User();
        user.setId(1L);
        Document doc = new Document();
        doc.setId(7L);
        doc.setUser(user);
        doc.setType(DocumentType.RG);
        doc.setFileName("rg.pdf");
        doc.setFilePath("http://localhost:8080/documents/files/rg.pdf");
        doc.setStatus(DocumentStatus.PENDENTE);

        when(documentRepository.findById(7L)).thenReturn(Optional.of(doc));
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse rejected = documentService.reject(7L, "  Foto borrada  ");
        assertEquals(DocumentStatus.REJEITADO, rejected.getStatus());
        assertEquals("Foto borrada", rejected.getRejectionReason());
        assertNotNull(rejected.getReviewedAt());

        DocumentResponse rejectedBlank = documentService.reject(7L, "   ");
        assertNull(rejectedBlank.getRejectionReason());

        DocumentResponse approved = documentService.approve(7L);
        assertEquals(DocumentStatus.APROVADO, approved.getStatus());
        assertNull(approved.getRejectionReason());
        assertNotNull(approved.getReviewedAt());
        verify(credentialService, times(3)).evaluateAndSync(1L);
    }

    @Test
    void updateWithFileClearsRejectionMetadataAndSkipsLocalDeleteForExternalProvider() {
        User user = new User();
        user.setId(1L);
        Document existing = new Document();
        existing.setId(8L);
        existing.setUser(user);
        existing.setType(DocumentType.RG);
        existing.setFileName("drive-rg.pdf");
        existing.setFilePath("https://drive.google.com/file/d/abc/view");
        existing.setStorageProvider(StorageProvider.GOOGLE_DRIVE);
        existing.setStorageKey("abc");
        existing.setStatus(DocumentStatus.REJEITADO);
        existing.setRejectionReason("Cortado");
        existing.setReviewedAt(java.time.LocalDateTime.now().minusDays(1));

        MockMultipartFile newFile = new MockMultipartFile("file", "new.pdf", "application/pdf", new byte[]{1, 2});
        when(documentRepository.findById(8L)).thenReturn(Optional.of(existing));
        when(storageService.getProvider()).thenReturn(StorageProvider.LOCAL);
        when(storageService.store(newFile, 1L, DocumentType.RG))
                .thenReturn(new StoredDocumentFile("new.pdf", "new-uuid.pdf", "application/pdf", 2));
        when(storageService.resolvePublicUrl("new-uuid.pdf", "http://localhost:8080"))
                .thenReturn("http://localhost:8080/documents/files/new-uuid.pdf");
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse updated = documentService.updateWithFile(8L, newFile, "RG", "http://localhost:8080");

        assertEquals(DocumentStatus.PENDENTE, updated.getStatus());
        assertEquals(StorageProvider.LOCAL, updated.getStorageProvider());
        assertNull(updated.getRejectionReason());
        assertNull(updated.getReviewedAt());
        assertNotNull(updated.getUploadedAt());
        verify(storageService, never()).deleteByKey(any());
        verify(storageService, never()).deleteByFilePath(any());
    }

    @Test
    void createAndUpdateRejectLocalStorageProviderSpoofing() {
        when(storageService.getProvider()).thenReturn(StorageProvider.LOCAL);

        CreateDocumentRequest req = new CreateDocumentRequest();
        req.setFileName("spoof.pdf");
        req.setFilePath("http://localhost:8080/documents/files/victim.pdf");
        req.setType(DocumentType.RG);
        req.setStorageProvider(StorageProvider.LOCAL);
        req.setStorageKey("victim.pdf");

        ResponseStatusException createEx = assertThrows(
                ResponseStatusException.class,
                () -> documentService.create(1L, req)
        );
        assertEquals(HttpStatus.BAD_REQUEST, createEx.getStatusCode());

        ResponseStatusException updateEx = assertThrows(
                ResponseStatusException.class,
                () -> documentService.update(8L, req)
        );
        assertEquals(HttpStatus.BAD_REQUEST, updateEx.getStatusCode());
        verify(documentRepository, never()).save(any());
    }

    @Test
    void deleteDefersFileCleanupUntilAfterTransactionCommit() {
        User user = new User();
        user.setId(1L);
        Document existing = new Document();
        existing.setId(5L);
        existing.setUser(user);
        existing.setType(DocumentType.RG);
        existing.setFileName("rg.pdf");
        existing.setFilePath("http://localhost:8080/documents/files/rg-uuid.pdf");
        existing.setStorageProvider(StorageProvider.LOCAL);
        existing.setStorageKey("rg-uuid.pdf");
        existing.setStatus(DocumentStatus.PENDENTE);

        when(documentRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(storageService.getProvider()).thenReturn(StorageProvider.LOCAL);

        TransactionSynchronizationManager.initSynchronization();
        try {
            documentService.delete(5L);
            verify(storageService, never()).deleteByKey(any());
            verify(storageService, never()).deleteByFilePath(any());

            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
            }
            verify(storageService).deleteByKey("rg-uuid.pdf");
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
