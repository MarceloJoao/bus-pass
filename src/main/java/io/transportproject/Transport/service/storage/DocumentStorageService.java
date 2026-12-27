package io.transportproject.Transport.service.storage;

import io.transportproject.Transport.entity.DocumentType;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentStorageService {

    StoredDocumentFile store(MultipartFile file, Long userId, DocumentType type);

    StoredDocumentResource loadAsResource(String storedFileName);

    void deleteByFilePath(String filePath);
}
