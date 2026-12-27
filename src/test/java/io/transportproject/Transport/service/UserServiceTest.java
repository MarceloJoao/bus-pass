package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateUserRequest;
import io.transportproject.Transport.dto.response.UserResponse;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService service;

    @Test
    void createPersistsAndReturnsPhone() {
        CreateUserRequest request = new CreateUserRequest();
        request.setName("Maria Silva");
        request.setEmail("maria@email.com");
        request.setPhone("84999990000");

        when(userRepository.existsByEmail("maria@email.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(3L);
            return u;
        });

        UserResponse response = service.create(request);

        assertEquals(3L, response.getId());
        assertEquals("Maria Silva", response.getName());
        assertEquals("maria@email.com", response.getEmail());
        assertEquals("84999990000", response.getPhone());
    }

    @Test
    void createThrowsConflictWhenEmailAlreadyExists() {
        CreateUserRequest request = new CreateUserRequest();
        request.setName("Maria Silva");
        request.setEmail("maria@email.com");

        when(userRepository.existsByEmail("maria@email.com")).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.create(request)
        );
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void findByIdThrowsNotFoundWhenMissing() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> service.findById(42L)
        );
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
