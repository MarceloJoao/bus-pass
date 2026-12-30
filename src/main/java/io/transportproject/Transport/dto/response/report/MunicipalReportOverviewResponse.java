package io.transportproject.Transport.dto.response.report;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class MunicipalReportOverviewResponse {

    private long totalStudentsWithProfile;
    private List<InstituteStudentCountResponse> studentsByInstitute;
    private List<ShiftStudentCountResponse> studentsByShift;
    private List<InstituteShiftStudentCountResponse> studentsByInstituteAndShift;
    private DocumentReviewSummaryResponse documents;
    private CredentialSummaryResponse credentials;
}
