package com.trimbook.service;

import com.trimbook.dto.AuthDtos.*;
import com.trimbook.entity.Barber;
import com.trimbook.entity.Role;
import com.trimbook.entity.User;
import com.trimbook.exception.ApiException;
import com.trimbook.repository.BarberRepository;
import com.trimbook.repository.UserRepository;
import com.trimbook.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final BarberRepository barberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        User user = User.builder()
                .name(request.name().trim())
                .email(request.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(Role.CUSTOMER)
                .build();
        user = userRepository.save(user);

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, toSummary(user));
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password()));

        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, toSummary(user));
    }

    public UserSummary getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toSummary(user);
    }

    public UserSummary toSummary(User user) {
        Long barberId = barberRepository.findByUserId(user.getId()).map(Barber::getId).orElse(null);
        return new UserSummary(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getRole(), barberId);
    }
}
