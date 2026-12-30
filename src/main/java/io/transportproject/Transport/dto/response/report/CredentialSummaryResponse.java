package io.transportproject.Transport.dto.response.report;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CredentialSummaryResponse {

    private long ativa;
    private long revogada;
    private long expirada;
    private long total;
}
