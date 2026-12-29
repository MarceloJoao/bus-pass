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
import io.transportproject.Transport.service.storage.StoredDocumentResource;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final DigitalCredentialService credentialService;

    @Transactional
    public DocumentResponse create(Long userId, CreateDocumentRequest request) {
        rejectManagedProviderOnJsonRequest(request.getStorageProvider());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        Document document = new Document();
        document.setUser(user);
        document.setType(request.getType());
        document.setFileName(request.getFileName());
        document.setFilePath(request.getFilePath());
        document.setStorageProvider(
                request.getStorageProvider() != null ? request.getStorageProvider() : StorageProvider.EXTERNAL_URL
        );
        document.setStorageKey(normalizeOptional(request.getStorageKey()));
        document.setStatus(DocumentStatus.PENDENTE);
        document.setUploadedAt(LocalDateTime.now());
        document.setRejectionReason(null);
        document.setReviewedAt(null);

        Document saved = documentRepository.save(document);
        credentialService.evaluateAndSync(userId);
        return mapToResponse(saved);
    }

    @Transactional
    public DocumentResponse upload(Long userId, MultipartFile file, String rawType, String baseUrl) {
        DocumentType documentType = DocumentType.fromValue(rawType);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        StoredDocumentFile stored = storageService.store(file, userId, documentType);
        registerRollbackCleanup(stored.storedFileName());

        Document document = new Document();
        document.setUser(user);
        document.setType(documentType);
        document.setFileName(stored.originalFileName());
        document.setFilePath(resolvePublicUrl(stored.storedFileName(), baseUrl));
        document.setStorageProvider(storageService.getProvider());
        document.setStorageKey(stored.storedFileName());
        document.setStatus(DocumentStatus.PENDENTE);
        document.setUploadedAt(LocalDateTime.now());
        document.setRejectionReason(null);
        document.setReviewedAt(null);

        Document saved = documentRepository.save(document);
        credentialService.evaluateAndSync(userId);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listByUser(Long userId) {
        return documentRepository.findByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse findById(Long id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));
        return mapToResponse(document);
    }

    @Transactional(readOnly = true)
    public StoredDocumentResource loadFile(String storedFileName) {
        return storageService.loadAsResource(storedFileName);
    }

    @Transactional
    public DocumentResponse approve(Long id) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        doc.setStatus(DocumentStatus.APROVADO);
        doc.setRejectionReason(null);
        doc.setReviewedAt(LocalDateTime.now());
        Document saved = documentRepository.save(doc);
        credentialService.evaluateAndSync(saved.getUser().getId());
        return mapToResponse(saved);
    }

    @Transactional
    public DocumentResponse reject(Long id) {
        return reject(id, null);
    }

    @Transactional
    public DocumentResponse reject(Long id, String rejectionReason) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        doc.setStatus(DocumentStatus.REJEITADO);
        doc.setRejectionReason(normalizeOptional(rejectionReason));
        doc.setReviewedAt(LocalDateTime.now());
        Document saved = documentRepository.save(doc);
        credentialService.evaluateAndSync(saved.getUser().getId());
        return mapToResponse(saved);
    }

    @Transactional
    public DocumentResponse update(Long id, CreateDocumentRequest request) {
        rejectManagedProviderOnJsonRequest(request.getStorageProvider());
        Document existingDocument = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        StorageProvider previousProvider = existingDocument.getStorageProvider();
        String previousKey = existingDocument.getStorageKey();
        String previousFilePath = existingDocument.getFilePath();

        existingDocument.setFileName(request.getFileName());
        existingDocument.setType(request.getType());
        existingDocument.setFilePath(request.getFilePath());
        existingDocument.setStorageProvider(
                request.getStorageProvider() != null ? request.getStorageProvider() : StorageProvider.EXTERNAL_URL
        );
        existingDocument.setStorageKey(normalizeOptional(request.getStorageKey()));
        existingDocument.setStatus(DocumentStatus.PENDENTE);
        existingDocument.setRejectionReason(null);
        existingDocument.setReviewedAt(null);
        existingDocument.setUploadedAt(LocalDateTime.now());

        Document saved = documentRepository.save(existingDocument);
        credentialService.evaluateAndSync(saved.getUser().getId());
        scheduleCleanupAfterCommit(previousProvider, previousKey, previousFilePath);
        return mapToResponse(saved);
    }

    @Transactional
    public DocumentResponse updateWithFile(Long id, MultipartFile file, String rawType, String baseUrl) {
        DocumentType documentType = DocumentType.fromValue(rawType);
        Document existingDocument = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        StorageProvider previousProvider = existingDocument.getStorageProvider();
        String previousKey = existingDocument.getStorageKey();
        String previousFilePath = existingDocument.getFilePath();
        Long ownerId = existingDocument.getUser().getId();

        StoredDocumentFile stored = storageService.store(file, ownerId, documentType);
        registerRollbackCleanup(stored.storedFileName());

        existingDocument.setFileName(stored.originalFileName());
        existingDocument.setType(documentType);
        existingDocument.setFilePath(resolvePublicUrl(stored.storedFileName(), baseUrl));
        existingDocument.setStorageProvider(storageService.getProvider());
        existingDocument.setStorageKey(stored.storedFileName());
        existingDocument.setStatus(DocumentStatus.PENDENTE);
        existingDocument.setRejectionReason(null);
        existingDocument.setReviewedAt(null);
        existingDocument.setUploadedAt(LocalDateTime.now());

        Document saved = documentRepository.save(existingDocument);
        credentialService.evaluateAndSync(ownerId);
        scheduleCleanupAfterCommit(previousProvider, previousKey, previousFilePath);
        return mapToResponse(saved);
    }

    @Transactional
    public DocumentResponse delete(Long id) {
        Document existingDocument = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        Long ownerId = existingDocument.getUser().getId();
        StorageProvider previousProvider = existingDocument.getStorageProvider();
        String previousKey = existingDocument.getStorageKey();
        String previousFilePath = existingDocument.getFilePath();

        documentRepository.delete(existingDocument);
        credentialService.evaluateAndSync(ownerId);
        scheduleCleanupAfterCommit(previousProvider, previousKey, previousFilePath);
        return mapToResponse(existingDocument);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listPending() {
        return documentRepository.findByStatus(DocumentStatus.PENDENTE)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listByType(DocumentType type) {
        return documentRepository.findByType(type)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private String resolvePublicUrl(String storedFileName, String baseUrl) {
        return storageService.resolvePublicUrl(storedFileName, baseUrl);
    }

    private void rejectManagedProviderOnJsonRequest(StorageProvider provider) {
        if (provider != null && provider == storageService.getProvider()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provedor LOCAL só pode ser utilizado via upload de arquivo"
            );
        }
    }

    private void registerRollbackCleanup(String storedKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    storageService.deleteByKey(storedKey);
                }
            }
        });
    }

    private void scheduleCleanupAfterCommit(
            StorageProvider previousProvider,
            String previousKey,
            String previousFilePath
    ) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cleanupManagedStorage(previousProvider, previousKey, previousFilePath);
                }
            });
            return;
        }
        cleanupManagedStorage(previousProvider, previousKey, previousFilePath);
    }

    private void cleanupManagedStorage(StorageProvider previousProvider, String previousKey, String previousFilePath) {
        if (previousProvider != null && previousProvider != storageService.getProvider()) {
            return;
        }
        if (previousKey != null && !previousKey.isBlank()) {
            storageService.deleteByKey(previousKey);
            return;
        }
        storageService.deleteByFilePath(previousFilePath);
    }

    private String normalizeOptional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }

    private DocumentResponse mapToResponse(Document document) {
        return DocumentResponse.builder()
                .id(document.getId())
                .userId(document.getUser().getId())
                .type(document.getType())
                .fileName(document.getFileName())
                .filePath(document.getFilePath())
                .status(document.getStatus())
                .storageProvider(document.getStorageProvider())
                .rejectionReason(document.getRejectionReason())
                .uploadedAt(document.getUploadedAt())
                .reviewedAt(document.getReviewedAt())
                .build();
    }
}
