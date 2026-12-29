package io.transportproject.Transport.dto.response.report;

import io.transportproject.Transport.entity.StudyShift;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InstituteShiftStudentCountResponse {

    private String instituteName;
    private StudyShift shift;
    private long studentCount;
}
