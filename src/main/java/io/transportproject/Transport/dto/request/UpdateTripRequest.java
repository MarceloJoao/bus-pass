package io.transportproject.Transport.dto.request;

import io.transportproject.Transport.entity.TripType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UpdateTripRequest {

    @NotBlank(message = "Origem é obrigatória")
    private String origin;

    @NotBlank(message = "Destino é obrigatório")
    private String destination;

    @NotNull(message = "Horário de partida é obrigatório")
    private LocalDateTime departureTime;

    @NotNull(message = "Tipo de viagem é obrigatório")
    private TripType type;

    @NotNull(message = "Quantidade de assentos é obrigatória")
    @Min(value = 0, message = "A quantidade de assentos não pode ser negativa")
    private Integer availableSeats;

    @NotBlank(message = "Detalhes da viagem são obrigatórios")
    private String details;
}
