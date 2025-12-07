package com.example.veiculos.infrastructure.adapters.input.web.rest.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VehicleResponse(
        Long id,
        String modelo,
        String marca,
        Integer ano,
        String cor,
        String descricao,
        String placa,
        BigDecimal precoUsd,
        BigDecimal precoBrl,
        Boolean ativo,
        LocalDateTime criadoEm,
        LocalDateTime atualizadoEm
) {
}
