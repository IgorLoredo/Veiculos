package com.example.veiculos.application.command;

import java.math.BigDecimal;

public record VehiclePatchCommand(
        String modelo,
        String marca,
        Integer ano,
        String cor,
        String descricao,
        String placa,
        BigDecimal precoBrl,
        Boolean ativo
) {
}
