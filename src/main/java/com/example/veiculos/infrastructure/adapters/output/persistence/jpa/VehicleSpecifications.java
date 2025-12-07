package com.example.veiculos.infrastructure.adapters.output.persistence.jpa;

import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.core.domain.model.Vehicle;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

public final class VehicleSpecifications {

    private VehicleSpecifications() {
    }

    public static Specification<Vehicle> build(VehicleFilter filter) {
        Specification<Vehicle> specification = Specification.where(isAtivo(filter));
        specification = specification.and(matchString("marca", filter.marcaOpt()));
        specification = specification.and(matchString("cor", filter.corOpt()));
        specification = specification.and(matchInteger("ano", filter.anoOpt()));
        specification = specification.and(minPrice(filter.minPrecoUsdOpt()));
        specification = specification.and(maxPrice(filter.maxPrecoUsdOpt()));
        return specification;
    }

    private static Specification<Vehicle> isAtivo(VehicleFilter filter) {
        return (root, query, builder) -> filter.ativoOpt().map(ativo -> builder.equal(root.get("ativo"), ativo))
                .orElseGet(() -> builder.equal(root.get("ativo"), true));
    }

    private static Specification<Vehicle> matchString(String field, java.util.Optional<String> value) {
        return (root, query, builder) -> value
                .map(val -> builder.like(builder.lower(root.get(field)), "%" + val.toLowerCase() + "%"))
                .orElse(null);
    }

    private static Specification<Vehicle> matchInteger(String field, java.util.Optional<Integer> value) {
        return (root, query, builder) -> value.map(val -> builder.equal(root.get(field), val)).orElse(null);
    }

    private static Specification<Vehicle> minPrice(java.util.Optional<BigDecimal> value) {
        return (root, query, builder) -> value.map(val -> builder.greaterThanOrEqualTo(root.get("precoUsd"), val)).orElse(null);
    }

    private static Specification<Vehicle> maxPrice(java.util.Optional<BigDecimal> value) {
        return (root, query, builder) -> value.map(val -> builder.lessThanOrEqualTo(root.get("precoUsd"), val)).orElse(null);
    }
}
