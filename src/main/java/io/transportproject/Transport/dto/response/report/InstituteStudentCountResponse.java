package io.transportproject.Transport.dto.response.report;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InstituteStudentCountResponse {

    private String instituteName;
    private long studentCount;
}
