package io.transportproject.Transport.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateTicketRequest {

    @NotNull(message = "ID do usuário é obrigatório")
    private Long userId;

    @NotNull(message = "ID da viagem é obrigatório")
    private Long tripId;

    @NotNull(message = "Número do assento é obrigatório")
    @Min(value = 1, message = "Número do assento deve ser maior que zero")
    private Integer seatNumber;
}