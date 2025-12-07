package com.example.veiculos.application.query;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.Optional;

@Builder
public record VehicleSearchQuery(
        String marca,
        Integer ano,
        String cor,
        BigDecimal minPrecoBrl,
        BigDecimal maxPrecoBrl,
        Boolean ativo
) {
    public Optional<String> marcaOpt() { return Optional.ofNullable(marca); }
    public Optional<Integer> anoOpt() { return Optional.ofNullable(ano); }
    public Optional<String> corOpt() { return Optional.ofNullable(cor); }
    public Optional<BigDecimal> minPrecoBrlOpt() { return Optional.ofNullable(minPrecoBrl); }
    public Optional<BigDecimal> maxPrecoBrlOpt() { return Optional.ofNullable(maxPrecoBrl); }
    public Optional<Boolean> ativoOpt() { return Optional.ofNullable(ativo); }
}
