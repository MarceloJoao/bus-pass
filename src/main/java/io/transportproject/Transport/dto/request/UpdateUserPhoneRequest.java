package io.transportproject.Transport.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserPhoneRequest {

    private static final String INVALID_PHONE_MESSAGE = "Informe um telefone válido com DDD.";

    @NotBlank(message = INVALID_PHONE_MESSAGE)
    @Size(max = 30, message = INVALID_PHONE_MESSAGE)
    @Pattern(regexp = "^\\D*(?:\\d\\D*){10,11}$", message = INVALID_PHONE_MESSAGE)
    private String phone;
}
