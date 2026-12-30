package io.transportproject.Transport.dto.response;

import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StorageProvider;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DocumentResponse {

    private Long id;
    private Long userId;
    private String fileName;
    private String filePath;
    private DocumentStatus status;
    private DocumentType type;
    private StorageProvider storageProvider;
    private String rejectionReason;
    private LocalDateTime uploadedAt;
    private LocalDateTime reviewedAt;
}
