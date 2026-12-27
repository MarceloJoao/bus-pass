package io.transportproject.Transport.service.storage;

public record StoredDocumentFile(
        String originalFileName,
        String storedFileName,
        String contentType,
        long size
) {
}
