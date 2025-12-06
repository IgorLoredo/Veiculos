package com.example.veiculos.service;

import com.example.veiculos.api.dto.VehicleFilter;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.core.exception.BusinessException;
import com.example.veiculos.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@SpringBootTest
@AutoConfigureTestDatabase
class VehicleServiceTest {

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private VehicleRepository vehicleRepository;

    @MockBean
    private CurrencyService currencyService;

    @BeforeEach
    void setup() {
        vehicleRepository.deleteAll();
        given(currencyService.getUsdBrlRate()).willReturn(new BigDecimal("5.00"));
        given(currencyService.convertUsdToBrl(any(BigDecimal.class), any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .multiply((BigDecimal) inv.getArgument(1))
                        .setScale(2, RoundingMode.HALF_UP));
        given(currencyService.convertBrlToUsd(any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .divide(new BigDecimal("5.00"), 2, RoundingMode.HALF_UP));
    }

    @Test
    void shouldRejectDuplicatePlate() {
        VehicleRequest request = new VehicleRequest("Onix", "Chevrolet", 2023, "Prata", "Hatch", "ABC1D23", new BigDecimal("100000"));
        vehicleService.createVehicle(request);

        assertThrows(BusinessException.class, () -> vehicleService.createVehicle(request));
    }

    @Test
    void shouldFilterByBrandAndColor() {
        vehicleService.createVehicle(new VehicleRequest("Pulse", "Fiat", 2024, "Vermelha", "SUV compacto", "ABC2D34", new BigDecimal("120000")));
        vehicleService.createVehicle(new VehicleRequest("Corolla", "Toyota", 2022, "Preto", "Sedan", "DEF3G45", new BigDecimal("150000")));

        VehicleFilter filter = VehicleFilter.builder()
                .marca("fiat")
                .cor("vermelha")
                .minPrecoUsd(new BigDecimal("15000"))
                .build();

        var response = vehicleService.findVehicles(filter, PageRequest.of(0, 10));
        assertThat(response.content()).hasSize(1);
        VehicleResponse only = response.content().getFirst();
        assertThat(only.marca()).isEqualToIgnoringCase("Fiat");
    }

    @Test
    void shouldFailPatchWithoutFields() {
        VehicleResponse created = vehicleService.createVehicle(
                new VehicleRequest("Civic", "Honda", 2021, "Azul", "Sedan", "GHI4J56", new BigDecimal("90000")));

        VehiclePatchRequest emptyPatch = new VehiclePatchRequest(null, null, null, null, null, null, null, null);
        assertThrows(BusinessException.class, () -> vehicleService.patchVehicle(created.id(), emptyPatch));
    }
}
