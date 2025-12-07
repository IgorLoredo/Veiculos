package com.example.veiculos.infrastructure.adapters.input.web.rest.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record VehicleRequest(
        @NotBlank(message = "Modelo é obrigatório")
        String modelo,

        @NotBlank(message = "Marca é obrigatória")
        String marca,

        @NotNull(message = "Ano é obrigatório")
        @Min(value = 1886, message = "Ano deve ser maior que 1885")
        @Max(value = 2100, message = "Ano inválido")
        Integer ano,

        @NotBlank(message = "Cor é obrigatória")
        String cor,

        @NotBlank(message = "Descrição é obrigatória")
        String descricao,

        @NotBlank(message = "Placa é obrigatória")
        @Pattern(regexp = "^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$", message = "Placa deve seguir o padrão brasileiro (ABC1D23)")
        String placa,

        @NotNull(message = "Preço em BRL é obrigatório")
        @DecimalMin(value = "0.01", message = "Preço deve ser maior que zero")
        BigDecimal precoBrl
) {
}
