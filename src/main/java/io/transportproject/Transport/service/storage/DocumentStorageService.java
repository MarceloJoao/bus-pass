package io.transportproject.Transport.service.storage;

import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StorageProvider;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentStorageService {

    StorageProvider getProvider();

    StoredDocumentFile store(MultipartFile file, Long userId, DocumentType type);

    String resolvePublicUrl(String storedFileName, String baseUrl);

    StoredDocumentResource loadAsResource(String storedFileName);

    void deleteByKey(String storageKey);

    void deleteByFilePath(String filePath);
}
