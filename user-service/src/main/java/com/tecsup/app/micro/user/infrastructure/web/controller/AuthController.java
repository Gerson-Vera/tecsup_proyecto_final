package com.tecsup.app.micro.user.infrastructure.web.controller;

import com.tecsup.app.micro.user.application.usecase.LoginUseCase;
import com.tecsup.app.micro.user.domain.model.User;
import com.tecsup.app.micro.user.infrastructure.security.JwtService;
import com.tecsup.app.micro.user.infrastructure.web.dto.LoginRequest;
import com.tecsup.app.micro.user.infrastructure.web.dto.LoginResponse;
import com.tecsup.app.micro.user.infrastructure.web.mapper.UserDtoMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST de autenticación
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final JwtService jwtService;
    private final UserDtoMapper userDtoMapper;

    /**
     * Autentica un usuario por email y contraseña y devuelve un JWT
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("REST request to login with email: {}", request.getEmail());

        User user = loginUseCase.execute(request.getEmail(), request.getPassword());
        String token = jwtService.generateToken(user.getId(), user.getEmail());

        LoginResponse response = LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getExpirationMs())
                .user(userDtoMapper.toResponse(user))
                .build();

        return ResponseEntity.ok(response);
    }
}
