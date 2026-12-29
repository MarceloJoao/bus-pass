package io.transportproject.Transport.dto.request;

import jakarta.validation.constraints.Future;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RenewCredentialRequest {

    @Future(message = "A data de validade deve ser futura")
    private LocalDateTime validUntil;
}
