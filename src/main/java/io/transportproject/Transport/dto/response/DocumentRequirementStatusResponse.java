package io.transportproject.Transport.dto.response;

import io.transportproject.Transport.entity.DocumentType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DocumentRequirementStatusResponse {

    private DocumentType type;
    private String status;
    private String rejectionReason;
}
