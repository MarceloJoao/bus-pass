package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateTripRequest;
import io.transportproject.Transport.dto.request.UpdateTripRequest;
import io.transportproject.Transport.dto.response.TripResponse;
import io.transportproject.Transport.entity.Trip;
import io.transportproject.Transport.entity.TripType;
import io.transportproject.Transport.repository.TripRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TripService {

    private final TripRepository repository;

    // Cadastrar viagem
    @Transactional
    public TripResponse create(CreateTripRequest request) {
        Integer seats = resolveSeatsOnCreate(request.getType(), request.getAvailableSeats());

        Trip trip = new Trip();
        trip.setOrigin(request.getOrigin());
        trip.setDestination(request.getDestination());
        trip.setDepartureTime(request.getDepartureTime());
        trip.setType(request.getType());
        trip.setAvailableSeats(seats);
        trip.setDetails(normalizeDetails(request.getDetails()));

        return mapToResponse(repository.save(trip));
    }

    // Atualizar viagem
    @Transactional
    public TripResponse update(Long id, UpdateTripRequest request) {
        Trip existingTrip = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Viagem não encontrada"));

        Integer seats = resolveSeatsOnUpdate(request.getType(), request.getAvailableSeats());

        existingTrip.setOrigin(request.getOrigin());
        existingTrip.setDestination(request.getDestination());
        existingTrip.setDepartureTime(request.getDepartureTime());
        existingTrip.setType(request.getType());
        existingTrip.setAvailableSeats(seats);
        existingTrip.setDetails(normalizeDetails(request.getDetails()));

        return mapToResponse(repository.save(existingTrip));
    }

    // Listar todas as viagens
    @Transactional(readOnly = true)
    public List<TripResponse> listAll() {
        return repository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TripResponse> listByType(TripType type) {
        return repository.findByType(type)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Buscar por ID
    @Transactional(readOnly = true)
    public TripResponse searchById(Long id) {
        Trip trip = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Viagem não encontrada"));
        return mapToResponse(trip);
    }

    // Deletar viagem
    @Transactional
    public void delete(Long id) {
        Trip existingTrip = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Viagem não encontrada"));
        repository.delete(existingTrip);
    }

    private Integer resolveSeatsOnCreate(TripType type, Integer availableSeats) {
        if (type == TripType.EMPRESA) {
            if (availableSeats == null || availableSeats < 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A viagem deve ter pelo menos 1 assento");
            }
            return availableSeats;
        }
        return availableSeats != null ? availableSeats : 0;
    }

    private Integer resolveSeatsOnUpdate(TripType type, Integer availableSeats) {
        if (type == TripType.EMPRESA) {
            if (availableSeats == null || availableSeats < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantidade de assentos é obrigatória");
            }
            return availableSeats;
        }
        return availableSeats != null ? availableSeats : 0;
    }

    private String normalizeDetails(String details) {
        return details != null ? details.trim() : "";
    }

    private TripResponse mapToResponse(Trip trip) {
        return TripResponse.builder()
                .id(trip.getId())
                .origin(trip.getOrigin())
                .destination(trip.getDestination())
                .departureTime(trip.getDepartureTime())
                .type(trip.getType())
                .availableSeats(trip.getAvailableSeats())
                .details(trip.getDetails())
                .build();
    }
}
