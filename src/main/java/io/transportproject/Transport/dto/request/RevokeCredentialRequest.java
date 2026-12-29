package io.transportproject.Transport.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RevokeCredentialRequest {

    @Size(max = 500, message = "O motivo da revogação deve ter no máximo 500 caracteres")
    private String revocationReason;
}
