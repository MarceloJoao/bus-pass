package io.transportproject.Transport.dto.request;

import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StorageProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateDocumentRequest {

    @NotBlank
    private String fileName;

    @NotBlank
    private String filePath;

    @NotNull
    private DocumentType type;

    private StorageProvider storageProvider;

    private String storageKey;
}
