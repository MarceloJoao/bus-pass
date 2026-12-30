package io.transportproject.Transport.service;

import io.transportproject.Transport.dto.request.CreateUserRequest;
import io.transportproject.Transport.dto.request.UpdateUserPhoneRequest;
import io.transportproject.Transport.dto.response.UserResponse;
import io.transportproject.Transport.entity.User;
import io.transportproject.Transport.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um usuário cadastrado com este e-mail"
            );
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());

        return mapToResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listAll() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));
        return mapToResponse(user);
    }

    @Transactional
    public UserResponse updatePhone(Long id, UpdateUserPhoneRequest request) {
        String rawPhone = request != null ? request.getPhone() : null;
        String normalizedPhone = rawPhone != null ? rawPhone.replaceAll("\\D", "") : "";
        if (normalizedPhone.length() < 10 || normalizedPhone.length() > 11) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um telefone válido com DDD.");
        }

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        user.setPhone(normalizedPhone);
        return mapToResponse(userRepository.save(user));
    }

    private UserResponse mapToResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .build();
    }
}