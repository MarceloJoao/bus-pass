package io.transportproject.Transport.controller;

import io.transportproject.Transport.config.ApiExceptionHandler;
import io.transportproject.Transport.config.SecurityConfig;
import io.transportproject.Transport.dto.response.TripResponse;
import io.transportproject.Transport.entity.TripType;
import io.transportproject.Transport.service.TripService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TripController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class TripControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TripService service;

    @Test
    void listSupportsOptionalTypeFilter() throws Exception {
        TripResponse municipal = TripResponse.builder()
                .id(1L)
                .origin("São José")
                .destination("IFRN")
                .departureTime(LocalDateTime.now().plusDays(1))
                .type(TripType.PREFEITURA)
                .availableSeats(0)
                .details("")
                .build();

        when(service.listAll()).thenReturn(List.of(municipal));
        when(service.listByType(TripType.PREFEITURA)).thenReturn(List.of(municipal));

        mockMvc.perform(get("/trips"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
        verify(service).listAll();

        mockMvc.perform(get("/trips").param("type", "PREFEITURA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("PREFEITURA"));
        verify(service).listByType(TripType.PREFEITURA);
    }

    @Test
    void createPrefeituraTripAllowsOmittingAvailableSeats() throws Exception {
        TripResponse created = TripResponse.builder()
                .id(10L)
                .origin("Centro")
                .destination("Campus")
                .departureTime(LocalDateTime.of(2027, 2, 1, 7, 0))
                .type(TripType.PREFEITURA)
                .availableSeats(0)
                .details("")
                .build();

        when(service.create(any())).thenReturn(created);

        mockMvc.perform(post("/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "origin": "Centro",
                                  "destination": "Campus",
                                  "departureTime": "2027-02-01T07:00:00",
                                  "type": "PREFEITURA",
                                  "details": ""
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.type").value("PREFEITURA"));
    }
}
