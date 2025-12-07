package com.example.veiculos.core.ports.in;

import com.example.veiculos.application.dto.AuthRequestDto;
import com.example.veiculos.application.dto.AuthResponseDto;

public interface AuthUseCase {
    AuthResponseDto login(AuthRequestDto request);
}
