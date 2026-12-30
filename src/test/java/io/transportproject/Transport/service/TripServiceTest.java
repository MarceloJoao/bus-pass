package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateTripRequest;
import io.transportproject.Transport.dto.request.UpdateTripRequest;
import io.transportproject.Transport.dto.response.TripResponse;
import io.transportproject.Transport.entity.Trip;
import io.transportproject.Transport.entity.TripType;
import io.transportproject.Transport.repository.TripRepository;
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
class TripServiceTest {

    @Mock
    private TripRepository repository;

    @InjectMocks
    private TripService service;

    @Test
    void createPersistsTypeAndDetailsAndReturnsResponse() {
        LocalDateTime departure = LocalDateTime.now().plusDays(2);
        CreateTripRequest request = new CreateTripRequest();
        request.setOrigin("Natal");
        request.setDestination("Mossoró");
        request.setDepartureTime(departure);
        request.setType(TripType.PREFEITURA);
        request.setAvailableSeats(40);
        request.setDetails("Saída da rodoviária");

        when(repository.save(any(Trip.class))).thenAnswer(invocation -> {
            Trip t = invocation.getArgument(0);
            t.setId(10L);
            return t;
        });

        TripResponse response = service.create(request);

        assertEquals(10L, response.getId());
        assertEquals("Natal", response.getOrigin());
        assertEquals("Mossoró", response.getDestination());
        assertEquals(departure, response.getDepartureTime());
        assertEquals(TripType.PREFEITURA, response.getType());
        assertEquals(40, response.getAvailableSeats());
        assertEquals("Saída da rodoviária", response.getDetails());
    }

    @Test
    void updateUpdatesAllFieldsIncludingAvailableSeats() {
        Trip existing = new Trip();
        existing.setId(5L);
        existing.setOrigin("A");
        existing.setDestination("B");
        existing.setAvailableSeats(10);

        LocalDateTime newTime = LocalDateTime.now().plusDays(3);
        UpdateTripRequest request = new UpdateTripRequest();
        request.setOrigin("C");
        request.setDestination("D");
        request.setDepartureTime(newTime);
        request.setType(TripType.EMPRESA);
        request.setAvailableSeats(0);
        request.setDetails("Lotada");

        when(repository.findById(5L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        TripResponse response = service.update(5L, request);

        assertEquals("C", response.getOrigin());
        assertEquals("D", response.getDestination());
        assertEquals(newTime, response.getDepartureTime());
        assertEquals(TripType.EMPRESA, response.getType());
        assertEquals(0, response.getAvailableSeats());
        assertEquals("Lotada", response.getDetails());
    }

    @Test
    void searchByIdThrowsNotFoundWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.searchById(99L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createPrefeituraTripAllowsNullAvailableSeatsAndNullDetails() {
        CreateTripRequest request = new CreateTripRequest();
        request.setOrigin("Natal");
        request.setDestination("Parnamirim");
        request.setDepartureTime(LocalDateTime.now().plusDays(1));
        request.setType(TripType.PREFEITURA);
        request.setAvailableSeats(null);
        request.setDetails(null);

        when(repository.save(any(Trip.class))).thenAnswer(inv -> inv.getArgument(0));

        TripResponse response = service.create(request);
        assertEquals(0, response.getAvailableSeats());
        assertEquals("", response.getDetails());
    }

    @Test
    void createEmpresaTripRejectsNullOrZeroAvailableSeats() {
        CreateTripRequest request = new CreateTripRequest();
        request.setOrigin("Natal");
        request.setDestination("Mossoró");
        request.setDepartureTime(LocalDateTime.now().plusDays(1));
        request.setType(TripType.EMPRESA);
        request.setAvailableSeats(0);
        request.setDetails("Comercial");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.create(request)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void listByTypeDelegatesToRepositoryFindByType() {
        Trip municipal = new Trip();
        municipal.setId(3L);
        municipal.setType(TripType.PREFEITURA);
        when(repository.findByType(TripType.PREFEITURA)).thenReturn(java.util.List.of(municipal));

        var result = service.listByType(TripType.PREFEITURA);
        assertEquals(1, result.size());
        assertEquals(TripType.PREFEITURA, result.get(0).getType());
    }
}
