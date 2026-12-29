package io.transportproject.Transport.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class StudentCredentialStatusResponse {

    private Long userId;
    private boolean eligible;
    private boolean profileCompleted;
    private List<DocumentRequirementStatusResponse> documentRequirements;
    private List<String> missingRequirements;
    private DigitalCredentialResponse credential;
}
