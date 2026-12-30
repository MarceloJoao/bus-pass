package io.transportproject.Transport.dto.response;

import io.transportproject.Transport.entity.CredentialStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class DigitalCredentialResponse {

    private Long id;
    private Long userId;
    private String qrCodeToken;
    private CredentialStatus status;
    private LocalDateTime issuedAt;
    private LocalDateTime validUntil;
    private String revocationReason;
}
