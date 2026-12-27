package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateDocumentRequest;
import io.transportproject.Transport.dto.response.DocumentResponse;
import io.transportproject.Transport.entity.Document;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.DocumentRepository;
import io.transportproject.Transport.repository.UserRepository;
import io.transportproject.Transport.service.storage.DocumentStorageService;
import io.transportproject.Transport.service.storage.StoredDocumentFile;
import io.transportproject.Transport.service.storage.StoredDocumentResource;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;

    public DocumentResponse create(Long userId, CreateDocumentRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        Document document = new Document();
        document.setUser(user);
        document.setType(request.getType());
        document.setFileName(request.getFileName());
        document.setFilePath(request.getFilePath());
        document.setStatus(DocumentStatus.PENDENTE);

        Document saved = documentRepository.save(document);
        return mapToResponse(saved);
    }

    public DocumentResponse upload(Long userId, MultipartFile file, String rawType, String baseUrl) {
        DocumentType documentType = DocumentType.fromValue(rawType);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        StoredDocumentFile stored = storageService.store(file, userId, documentType);

        Document document = new Document();
        document.setUser(user);
        document.setType(documentType);
        document.setFileName(stored.originalFileName());
        document.setFilePath(buildFileUrl(baseUrl, stored.storedFileName()));
        document.setStatus(DocumentStatus.PENDENTE);

        return mapToResponse(documentRepository.save(document));
    }

    public List<DocumentResponse> listByUser(Long userId) {
        return documentRepository.findByUserId(userId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public DocumentResponse findById(Long id) {
        Document document = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));
        return mapToResponse(document);
    }

    public StoredDocumentResource loadFile(String storedFileName) {
        return storageService.loadAsResource(storedFileName);
    }

    public DocumentResponse approve(Long id) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        doc.setStatus(DocumentStatus.APROVADO);
        return mapToResponse(documentRepository.save(doc));
    }

    public DocumentResponse reject(Long id) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        doc.setStatus(DocumentStatus.REJEITADO);
        return mapToResponse(documentRepository.save(doc));
    }

    public DocumentResponse update(Long id, CreateDocumentRequest request) {
        Document existingDocument = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        existingDocument.setFileName(request.getFileName());
        existingDocument.setType(request.getType());
        existingDocument.setFilePath(request.getFilePath());
        existingDocument.setStatus(DocumentStatus.PENDENTE);

        return mapToResponse(documentRepository.save(existingDocument));
    }

    public DocumentResponse updateWithFile(Long id, MultipartFile file, String rawType, String baseUrl) {
        DocumentType documentType = DocumentType.fromValue(rawType);
        Document existingDocument = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        String previousFilePath = existingDocument.getFilePath();
        Long ownerId = existingDocument.getUser().getId();
        StoredDocumentFile stored = storageService.store(file, ownerId, documentType);

        existingDocument.setFileName(stored.originalFileName());
        existingDocument.setType(documentType);
        existingDocument.setFilePath(buildFileUrl(baseUrl, stored.storedFileName()));
        existingDocument.setStatus(DocumentStatus.PENDENTE);

        Document saved = documentRepository.save(existingDocument);
        storageService.deleteByFilePath(previousFilePath);
        return mapToResponse(saved);
    }

    public DocumentResponse delete(Long id) {
        Document existingDocument = documentRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Documento não encontrado"));

        documentRepository.delete(existingDocument);
        storageService.deleteByFilePath(existingDocument.getFilePath());
        return mapToResponse(existingDocument);
    }

    public List<DocumentResponse> listPending() {
        return documentRepository.findByStatus(DocumentStatus.PENDENTE)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<DocumentResponse> listByType(DocumentType type) {
        return documentRepository.findByType(type)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private String buildFileUrl(String baseUrl, String storedFileName) {
        String normalizedBase = baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
        return normalizedBase + "/documents/files/" + storedFileName;
    }

    private DocumentResponse mapToResponse(Document document) {
        return DocumentResponse.builder()
                .id(document.getId())
                .userId(document.getUser().getId())
                .type(document.getType())
                .fileName(document.getFileName())
                .filePath(document.getFilePath())
                .status(document.getStatus())
                .build();
    }
}
