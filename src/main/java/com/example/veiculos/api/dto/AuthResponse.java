package com.example.veiculos.api.dto;

public record AuthResponse(String token, long expiresInSeconds) {
}
