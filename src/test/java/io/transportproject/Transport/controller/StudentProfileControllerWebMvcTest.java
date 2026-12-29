package io.transportproject.Transport.controller;

import io.transportproject.Transport.config.ApiExceptionHandler;
import io.transportproject.Transport.config.SecurityConfig;
import io.transportproject.Transport.dto.response.StudentProfileResponse;
import io.transportproject.Transport.entity.StudyShift;
import io.transportproject.Transport.service.StudentProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(StudentProfileController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class StudentProfileControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StudentProfileService service;

    @Test
    void upsertProfileReturnsOkWithNormalizedFields() throws Exception {
        StudentProfileResponse response = StudentProfileResponse.builder()
                .id(1L)
                .userId(1L)
                .instituteName("IFRN Campus Central")
                .courseName("Sistemas para Internet")
                .shift(StudyShift.NOTURNO)
                .build();

        when(service.upsert(eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/students/1/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "instituteName": "IFRN Campus Central",
                                  "courseName": "Sistemas para Internet",
                                  "shift": "NOTURNO"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.instituteName").value("IFRN Campus Central"))
                .andExpect(jsonPath("$.courseName").value("Sistemas para Internet"))
                .andExpect(jsonPath("$.shift").value("NOTURNO"));
    }

    @Test
    void upsertProfileRejectsBlankInstituteOrInvalidShiftWithBadRequest() throws Exception {
        mockMvc.perform(put("/students/1/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "instituteName": "   ",
                                  "courseName": "Direito",
                                  "shift": "MATUTINO"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/students/1/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "instituteName": "IFRN",
                                  "courseName": "Direito",
                                  "shift": "INTEGRAL"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getProfileReturnsOkOrNotFoundJson() throws Exception {
        StudentProfileResponse response = StudentProfileResponse.builder()
                .id(1L)
                .userId(1L)
                .instituteName("IFRN")
                .courseName("Redes")
                .shift(StudyShift.MATUTINO)
                .build();

        when(service.findByUserId(1L)).thenReturn(response);
        when(service.findByUserId(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Perfil estudantil não encontrado"));

        mockMvc.perform(get("/students/1/profile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.instituteName").value("IFRN"))
                .andExpect(jsonPath("$.shift").value("MATUTINO"));

        mockMvc.perform(get("/students/999/profile"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Perfil estudantil não encontrado"));
    }
}
