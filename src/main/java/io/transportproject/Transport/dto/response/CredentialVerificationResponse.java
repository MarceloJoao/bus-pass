package io.transportproject.Transport.dto.response;

import io.transportproject.Transport.entity.CredentialStatus;
import io.transportproject.Transport.entity.StudyShift;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CredentialVerificationResponse {

    private boolean valid;
    private CredentialStatus status;
    private String studentName;
    private String instituteName;
    private String courseName;
    private StudyShift shift;
    private LocalDateTime validUntil;
    private String message;
}
