package io.transportproject.Transport.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RejectDocumentRequest {

    @Size(max = 500, message = "O motivo da rejeição deve ter no máximo 500 caracteres")
    private String rejectionReason;
}
