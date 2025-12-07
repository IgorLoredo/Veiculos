package com.example.veiculos.infrastructure.adapters.input.web.rest.dto;

public record AuthResponse(String token, long expiresInSeconds) {
}
