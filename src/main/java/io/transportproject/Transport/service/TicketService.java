package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateTicketRequest;
import io.transportproject.Transport.dto.response.TicketResponse;
import io.transportproject.Transport.entity.Ticket;
import io.transportproject.Transport.entity.Trip;
import io.transportproject.Transport.entity.TripType;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.TicketRepository;
import io.transportproject.Transport.repository.TripRepository;
import io.transportproject.Transport.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final TripRepository tripRepository;

    @Transactional
    public TicketResponse buy(CreateTicketRequest request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        Trip trip = tripRepository.findById(request.getTripId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Viagem não encontrada"));

        if (trip.getType() == TripType.PREFEITURA) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Viagens da prefeitura utilizam carteirinha digital e não permitem reserva de assento"
            );
        }

        if (trip.getDepartureTime() != null && trip.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não é possível comprar passagem para uma viagem que já partiu"
            );
        }

        if (request.getSeatNumber() == null || request.getSeatNumber() < 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Número do assento deve ser maior que zero"
            );
        }

        if (trip.getAvailableSeats() == null || trip.getAvailableSeats() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não há assentos disponíveis para esta viagem"
            );
        }

        boolean seatExists = ticketRepository
                .existsByTripIdAndSeatNumber(request.getTripId(), request.getSeatNumber());

        if (seatExists) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Assento já está ocupado");
        }

        trip.setAvailableSeats(trip.getAvailableSeats() - 1);
        tripRepository.save(trip);

        Ticket ticket = new Ticket();
        ticket.setUser(user);
        ticket.setTrip(trip);
        ticket.setSeatNumber(request.getSeatNumber());
        ticket.setPaid(false);

        return mapToResponse(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> listAll() {
        return ticketRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private TicketResponse mapToResponse(Ticket ticket) {
        return TicketResponse.builder()
                .id(ticket.getId())
                .userId(ticket.getUser().getId())
                .tripId(ticket.getTrip().getId())
                .seatNumber(ticket.getSeatNumber())
                .paid(ticket.getPaid())
                .build();
    }
}