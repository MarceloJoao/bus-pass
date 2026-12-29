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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TripRepository tripRepository;

    @InjectMocks
    private TicketService service;

    private User sampleUser() {
        User user = new User();
        user.setId(1L);
        user.setName("João");
        user.setEmail("joao@email.com");
        return user;
    }

    private Trip sampleTrip(LocalDateTime departureTime, int availableSeats) {
        Trip trip = new Trip();
        trip.setId(2L);
        trip.setType(TripType.EMPRESA);
        trip.setDepartureTime(departureTime);
        trip.setAvailableSeats(availableSeats);
        return trip;
    }

    private CreateTicketRequest sampleRequest(int seatNumber) {
        CreateTicketRequest request = new CreateTicketRequest();
        request.setUserId(1L);
        request.setTripId(2L);
        request.setSeatNumber(seatNumber);
        return request;
    }

    @Test
    void buyDecrementsAvailableSeatsAndReturnsResponse() {
        User user = sampleUser();
        Trip trip = sampleTrip(LocalDateTime.now().plusDays(1), 5);
        CreateTicketRequest request = sampleRequest(12);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(tripRepository.findById(2L)).thenReturn(Optional.of(trip));
        when(ticketRepository.existsByTripIdAndSeatNumber(2L, 12)).thenReturn(false);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> {
            Ticket t = invocation.getArgument(0);
            t.setId(100L);
            return t;
        });

        TicketResponse response = service.buy(request);

        assertEquals(100L, response.getId());
        assertEquals(1L, response.getUserId());
        assertEquals(2L, response.getTripId());
        assertEquals(12, response.getSeatNumber());
        assertEquals(Boolean.FALSE, response.getPaid());
        assertEquals(4, trip.getAvailableSeats());
        verify(tripRepository).save(trip);
    }

    @Test
    void buyRejectsPastTripWithBadRequest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(tripRepository.findById(2L)).thenReturn(Optional.of(sampleTrip(LocalDateTime.now().minusHours(1), 10)));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.buy(sampleRequest(1))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void buyRejectsWhenNoSeatsAvailableWithConflict() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(tripRepository.findById(2L)).thenReturn(Optional.of(sampleTrip(LocalDateTime.now().plusDays(1), 0)));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.buy(sampleRequest(1))
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void buyRejectsOccupiedSeatWithConflict() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(tripRepository.findById(2L)).thenReturn(Optional.of(sampleTrip(LocalDateTime.now().plusDays(1), 3)));
        when(ticketRepository.existsByTripIdAndSeatNumber(2L, 7)).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.buy(sampleRequest(7))
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(tripRepository, never()).save(any());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void buyRejectsInvalidSeatNumberWithBadRequest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(tripRepository.findById(2L)).thenReturn(Optional.of(sampleTrip(LocalDateTime.now().plusDays(1), 3)));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.buy(sampleRequest(0))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void buyRejectsPrefeituraTripWithBadRequest() {
        Trip municipalTrip = sampleTrip(LocalDateTime.now().plusDays(1), 40);
        municipalTrip.setType(TripType.PREFEITURA);

        when(userRepository.findById(1L)).thenReturn(Optional.of(sampleUser()));
        when(tripRepository.findById(2L)).thenReturn(Optional.of(municipalTrip));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.buy(sampleRequest(1))
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(ticketRepository, never()).save(any());
        verify(tripRepository, never()).save(any());
    }
}
