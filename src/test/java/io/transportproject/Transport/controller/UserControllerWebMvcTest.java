package io.transportproject.Transport.controller;

import io.transportproject.Transport.config.ApiExceptionHandler;
import io.transportproject.Transport.config.SecurityConfig;
import io.transportproject.Transport.dto.request.UpdateUserPhoneRequest;
import io.transportproject.Transport.dto.response.UserResponse;
import io.transportproject.Transport.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, ApiExceptionHandler.class})
class UserControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService service;

    @Test
    void corsPreflightAllowsPatchForUserPhoneEndpoint() throws Exception {
        mockMvc.perform(options("/users/1/phone")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS, containsString("PATCH")));
    }

    @Test
    void updatePhoneReturns200WithUpdatedUser() throws Exception {
        UserResponse response = UserResponse.builder()
                .id(1L)
                .name("João Silva")
                .email("joao@email.com")
                .phone("84911111111")
                .build();

        when(service.updatePhone(eq(1L), argThat(req -> req != null && "84911111111".equals(req.getPhone()))))
                .thenReturn(response);

        mockMvc.perform(patch("/users/1/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": "84911111111"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("João Silva"))
                .andExpect(jsonPath("$.email").value("joao@email.com"))
                .andExpect(jsonPath("$.phone").value("84911111111"));
    }

    @Test
    void updatePhoneAcceptsFormatted11And10DigitPhones() throws Exception {
        when(service.updatePhone(eq(1L), any(UpdateUserPhoneRequest.class)))
                .thenReturn(UserResponse.builder()
                        .id(1L)
                        .name("João Silva")
                        .email("joao@email.com")
                        .phone("84911111111")
                        .build())
                .thenReturn(UserResponse.builder()
                        .id(1L)
                        .name("João Silva")
                        .email("joao@email.com")
                        .phone("8432111234")
                        .build());

        mockMvc.perform(patch("/users/1/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\": \"(84) 91111-1111\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("84911111111"));

        mockMvc.perform(patch("/users/1/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\": \"(84) 3211-1234\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("8432111234"));
    }

    @Test
    void updatePhoneReturns400ForInvalidPayloads() throws Exception {
        String tooLong = "1".repeat(31);
        for (String body : new String[]{
                "{}",
                "{\"phone\": null}",
                "{\"phone\": \"\"}",
                "{\"phone\": \"   \"}",
                "{\"phone\": \"() -\"}",
                "{\"phone\": \"12345\"}",
                "{\"phone\": \"849111111\"}",
                "{\"phone\": \"849111111112\"}",
                "{\"phone\": \"" + tooLong + "\"}"
        }) {
            mockMvc.perform(patch("/users/1/phone")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.error").value("Informe um telefone válido com DDD."))
                    .andExpect(jsonPath("$.fields.phone").value("Informe um telefone válido com DDD."));
        }

        verifyNoInteractions(service);
    }

    @Test
    void updatePhoneReturns400WhenJsonIsMalformed() throws Exception {
        mockMvc.perform(patch("/users/1/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void updatePhoneReturns404WhenUserDoesNotExist() throws Exception {
        when(service.updatePhone(eq(99L), any(UpdateUserPhoneRequest.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        mockMvc.perform(patch("/users/99/phone")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone": "84911111111"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Usuário não encontrado"));
    }
}
