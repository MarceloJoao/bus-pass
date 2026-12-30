package io.transportproject.Transport.dto.response.report;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DocumentReviewSummaryResponse {

    private long pendente;
    private long aprovado;
    private long rejeitado;
    private long total;
}
