package io.transportproject.Transport.dto.response;

import io.transportproject.Transport.entity.StudyShift;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class StudentProfileResponse {

    private Long id;
    private Long userId;
    private String instituteName;
    private String courseName;
    private StudyShift shift;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
