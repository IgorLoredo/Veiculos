package com.example.veiculos.infrastructure.adapters.input.web.rest;

import com.example.veiculos.application.dto.AuthRequestDto;
import com.example.veiculos.application.dto.AuthResponseDto;
import com.example.veiculos.core.ports.in.AuthUseCase;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.AuthRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.AuthResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthUseCase authUseCase;

    @PostMapping("/login")
    @ResponseStatus(HttpStatus.OK)
    public AuthResponse login(@Valid @RequestBody AuthRequest request) {
        log.info("Login attempt user={}", request.username());
        AuthResponseDto responseDto = authUseCase.login(new AuthRequestDto(request.username(), request.password()));
        AuthResponse response = new AuthResponse(responseDto.token(), responseDto.expiresIn());
        log.info("Login success user={}", request.username());
        return response;
    }
}
