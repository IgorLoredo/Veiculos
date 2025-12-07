package com.example.veiculos.api;

import com.example.veiculos.api.dto.AuthRequest;
import com.example.veiculos.api.dto.AuthResponse;
import com.example.veiculos.application.port.in.AuthUseCase;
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
        AuthResponse expected = new AuthResponse("jwt-token", 1800L);

        when(authUseCase.login(request)).thenReturn(expected);

        AuthResponse response = authController.login(request);

        assertThat(response).isEqualTo(expected);
        verify(authUseCase).login(request);
    }
}
