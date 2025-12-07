package com.example.veiculos.api;

import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.AuthRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.AuthResponse;
import com.example.veiculos.application.dto.AuthRequestDto;
import com.example.veiculos.application.dto.AuthResponseDto;
import com.example.veiculos.core.ports.in.AuthUseCase;
import com.example.veiculos.infrastructure.adapters.input.web.rest.AuthController;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthUseCase authUseCase;

    @InjectMocks
    private AuthController authController;

    @Test
    void shouldAuthenticateAndReturnToken() {
        AuthRequest request = new AuthRequest("admin", "secret");
        AuthResponseDto expectedDto = new AuthResponseDto("jwt-token", 1800L);

        when(authUseCase.login(new AuthRequestDto(request.username(), request.password()))).thenReturn(expectedDto);

        AuthResponse response = authController.login(request);

        assertThat(response.token()).isEqualTo(expectedDto.token());
        assertThat(response.expiresInSeconds()).isEqualTo(expectedDto.expiresIn());
        verify(authUseCase).login(new AuthRequestDto(request.username(), request.password()));
    }
}
