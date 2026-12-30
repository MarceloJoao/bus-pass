package io.transportproject.Transport.dto.request;

import io.transportproject.Transport.entity.StudyShift;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpsertStudentProfileRequest {

    @NotBlank(message = "Nome da instituição é obrigatório")
    @Size(max = 160, message = "Nome da instituição deve ter no máximo 160 caracteres")
    private String instituteName;

    @NotBlank(message = "Nome do curso é obrigatório")
    @Size(max = 160, message = "Nome do curso deve ter no máximo 160 caracteres")
    private String courseName;

    @NotNull(message = "Turno de estudo é obrigatório")
    private StudyShift shift;
}
