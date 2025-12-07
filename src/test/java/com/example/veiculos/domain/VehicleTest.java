package com.example.veiculos.domain;

import com.example.veiculos.domain.model.Vehicle;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class VehicleTest {

    @Test
    void shouldSetDefaultsOnPrePersist() {
        Vehicle vehicle = Vehicle.builder()
                .modelo("HB20")
                .marca("Hyundai")
                .ano(2024)
                .cor("Azul")
                .descricao("Hatch")
                .placa(com.example.veiculos.domain.model.valueobjects.Placa.of("ABC1D23"))
                .preco(com.example.veiculos.domain.model.valueobjects.Preco.usd(new BigDecimal("20000")))
                .build();

        vehicle.onCreate();

        assertThat(vehicle.getCriadoEm()).isNotNull();
        assertThat(vehicle.getAtualizadoEm()).isNotNull();
        assertThat(vehicle.getAtivo()).isTrue();
    }

    @Test
    void shouldHonorProvidedAtivoOnPrePersist() {
        Vehicle vehicle = Vehicle.builder()
                .modelo("Onix")
                .marca("Chevrolet")
                .ano(2023)
                .cor("Prata")
                .descricao("Hatch")
                .placa(com.example.veiculos.domain.model.valueobjects.Placa.of("DEF2G34"))
                .preco(com.example.veiculos.domain.model.valueobjects.Preco.usd(new BigDecimal("18000")))
                .ativo(false)
                .build();

        vehicle.onCreate();

        assertThat(vehicle.getAtivo()).isFalse();
    }

    @Test
    void shouldUpdateTimestampOnPreUpdate() throws InterruptedException {
        Vehicle vehicle = Vehicle.builder()
                .modelo("Compass")
                .marca("Jeep")
                .ano(2024)
                .cor("Preto")
                .descricao("SUV")
                .placa(com.example.veiculos.domain.model.valueobjects.Placa.of("HIJ3K45"))
                .preco(com.example.veiculos.domain.model.valueobjects.Preco.usd(new BigDecimal("32000")))
                .build();
        vehicle.onCreate();

        LocalDateTime initialUpdated = vehicle.getAtualizadoEm();
        Thread.sleep(5);
        vehicle.onUpdate();

        assertThat(vehicle.getAtualizadoEm()).isAfter(initialUpdated);
        assertThat(vehicle.getCriadoEm()).isEqualTo(initialUpdated);
    }
}
