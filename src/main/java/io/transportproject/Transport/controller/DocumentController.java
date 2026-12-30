package io.transportproject.Transport.controller;

import io.transportproject.Transport.dto.request.CreateDocumentRequest;
import io.transportproject.Transport.dto.request.RejectDocumentRequest;
import io.transportproject.Transport.dto.response.DocumentResponse;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.service.DocumentService;
import io.transportproject.Transport.service.storage.StoredDocumentResource;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

    // upload físico de documento (multipart/form-data)
    @PostMapping(value = "/user/{userId}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> upload(
            @PathVariable Long userId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type
    ) {
        DocumentResponse created = service.upload(userId, file, type, currentBaseUrl());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // criar documento para usuário via JSON (compatibilidade)
    @PostMapping(value = "/user/{userId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public DocumentResponse create(
            @PathVariable Long userId,
            @Valid @RequestBody CreateDocumentRequest request
    ) {
        return service.create(userId, request);
    }

    // listar documentos do usuário
    @GetMapping("/user/{userId}")
    public List<DocumentResponse> list(@PathVariable Long userId) {
        return service.listByUser(userId);
    }

    @GetMapping("/pending")
    public List<DocumentResponse> listPending() {
        return service.listPending();
    }

    @GetMapping("/type/{type}")
    public List<DocumentResponse> listByType(@PathVariable DocumentType type) {
        return service.listByType(type);
    }

    // buscar arquivo físico salvo localmente
    @GetMapping("/files/{storedFileName:.+}")
    public ResponseEntity<Resource> getFile(@PathVariable String storedFileName) {
        StoredDocumentResource stored = service.loadFile(storedFileName);
        String contentDisposition = ContentDisposition.inline()
                .filename(stored.fileName(), StandardCharsets.UTF_8)
                .build()
                .toString();

        return ResponseEntity.ok()
                .contentType(stored.mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition)
                .body(stored.resource());
    }

    // buscar documento por ID
    @GetMapping("/{id}")
    public DocumentResponse getById(@PathVariable Long id) {
        return service.findById(id);
    }

    // aprovar documento
    @PutMapping("/{id}/approve")
    public DocumentResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    // rejeitar documento
    @PutMapping("/{id}/reject")
    public DocumentResponse reject(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RejectDocumentRequest request
    ) {
        String reason = request != null ? request.getRejectionReason() : null;
        return service.reject(id, reason);
    }

    // atualizar/reenviar documento com arquivo físico (multipart/form-data)
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentResponse updateWithFile(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type
    ) {
        return service.updateWithFile(id, file, type, currentBaseUrl());
    }

    // atualizar documento via JSON (compatibilidade)
    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public DocumentResponse update(
            @PathVariable Long id,
            @Valid @RequestBody CreateDocumentRequest request
    ) {
        return service.update(id, request);
    }

    // deletar documento
    @DeleteMapping("/{id}")
    public DocumentResponse delete(@PathVariable Long id) {
        return service.delete(id);
    }

    private String currentBaseUrl() {
        return ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
    }
}
