package com.example.veiculos.application.query;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Filtro interno usado pelo adaptador de persistência. Os valores monetários são esperados em USD,
 * preservando a base de dados em uma única moeda.
 */
@Builder
public record VehicleFilter(
        String marca,
        Integer ano,
        String cor,
        BigDecimal minPrecoUsd,
        BigDecimal maxPrecoUsd,
        Boolean ativo
) {
    public Optional<String> marcaOpt() { return Optional.ofNullable(marca); }
    public Optional<Integer> anoOpt() { return Optional.ofNullable(ano); }
    public Optional<String> corOpt() { return Optional.ofNullable(cor); }
    public Optional<BigDecimal> minPrecoUsdOpt() { return Optional.ofNullable(minPrecoUsd); }
    public Optional<BigDecimal> maxPrecoUsdOpt() { return Optional.ofNullable(maxPrecoUsd); }
    public Optional<Boolean> ativoOpt() { return Optional.ofNullable(ativo); }
}
