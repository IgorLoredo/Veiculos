package com.example.veiculos.repository;

import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.domain.model.Vehicle;
import com.example.veiculos.domain.model.valueobjects.Placa;
import com.example.veiculos.domain.model.valueobjects.Preco;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
class VehicleRepositoryTest {

    @Autowired
    private VehicleRepository repository;

    @Test
    void shouldFilterByMarcaAndPrecoAndIgnoreInactive() {
        Vehicle v1 = Vehicle.builder()
                .modelo("Pulse")
                .marca("Fiat")
                .ano(2024)
                .cor("Vermelha")
                .descricao("SUV")
                .placa(Placa.of("ABC1D23"))
                .preco(Preco.usd(new BigDecimal("20000")))
                .build();
        Vehicle v2 = Vehicle.builder()
                .modelo("Corolla")
                .marca("Toyota")
                .ano(2022)
                .cor("Preto")
                .descricao("Sedan")
                .placa(Placa.of("DEF4G56"))
                .preco(Preco.usd(new BigDecimal("15000")))
                .build();
        Vehicle v3 = Vehicle.builder()
                .modelo("Uno")
                .marca("Fiat")
                .ano(2010)
                .cor("Branco")
                .descricao("Hatch")
                .placa(Placa.of("HIJ7K89"))
                .preco(Preco.usd(new BigDecimal("8000")))
                .ativo(false)
                .build();
        repository.saveAll(List.of(v1, v2, v3));

        VehicleFilter filter = VehicleFilter.builder()
                .marca("fiat")
                .minPrecoUsd(new BigDecimal("15000"))
                .maxPrecoUsd(new BigDecimal("22000"))
                .build();

        var results = repository.findAll(VehicleSpecifications.build(filter));
        assertThat(results).hasSize(1);
        assertThat(results.getFirst().getPlaca().getValor()).isEqualTo("ABC1D23");
    }

    @Test
    void shouldEnforceUniquePlate() {
        Vehicle v1 = Vehicle.builder()
                .modelo("Model S")
                .marca("Tesla")
                .ano(2023)
                .cor("Branco")
                .descricao("EV")
                .placa(Placa.of("TES1L23"))
                .preco(Preco.usd(new BigDecimal("50000")))
                .build();
        Vehicle v2 = Vehicle.builder()
                .modelo("Model 3")
                .marca("Tesla")
                .ano(2024)
                .cor("Preto")
                .descricao("EV")
                .placa(Placa.of("TES1L23"))
                .preco(Preco.usd(new BigDecimal("40000")))
                .build();

        repository.saveAndFlush(v1);
        assertThrows(DataIntegrityViolationException.class, () -> repository.saveAndFlush(v2));
    }
}
