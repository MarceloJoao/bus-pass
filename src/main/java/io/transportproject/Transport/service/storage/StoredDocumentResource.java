package io.transportproject.Transport.service.storage;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

public record StoredDocumentResource(
        Resource resource,
        MediaType mediaType,
        String fileName
) {
}
