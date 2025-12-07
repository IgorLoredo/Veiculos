package com.example.veiculos.application.port.in;

import com.example.veiculos.api.dto.AuthRequest;
import com.example.veiculos.api.dto.AuthResponse;

public interface AuthUseCase {
    AuthResponse login(AuthRequest request);
}
