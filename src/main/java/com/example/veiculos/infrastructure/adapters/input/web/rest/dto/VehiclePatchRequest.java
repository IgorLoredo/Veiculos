package com.example.veiculos.infrastructure.adapters.input.web.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VehiclePatchRequest(
        String modelo,
        String marca,
        @Min(1886) @Max(2100) Integer ano,
        String cor,
        String descricao,
        @Pattern(regexp = "^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$", message = "Placa deve seguir o padrão brasileiro (ABC1D23)")
        String placa,
        @DecimalMin(value = "0.01", message = "Preço deve ser maior que zero")
        BigDecimal precoBrl,
        Boolean ativo
) {
}
