package com.example.veiculos.service;

import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.core.exception.BusinessException;
import com.example.veiculos.core.exception.NotFoundException;
import com.example.veiculos.application.port.out.CurrencyPort;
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
    private CurrencyPort currencyService;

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
        given(currencyService.convertBrlToUsd(any(BigDecimal.class), any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .divide((BigDecimal) inv.getArgument(1), 2, RoundingMode.HALF_UP));
    }

    @Test
    void shouldRejectDuplicatePlate() {
        VehicleRequest request = new VehicleRequest("Onix", "Chevrolet", 2023, "Prata", "Hatch", "ABC1D23", new BigDecimal("100000"));
        vehicleService.createVehicle(request);

        assertThrows(BusinessException.class, () -> vehicleService.createVehicle(request));
    }

    @Test
    void shouldFailWhenPriceRangeInvalid() {
        VehicleFilter filter = VehicleFilter.builder()
                .minPrecoUsd(new BigDecimal("20000"))
                .maxPrecoUsd(new BigDecimal("10000"))
                .build();

        assertThrows(BusinessException.class, () -> vehicleService.findVehicles(filter, PageRequest.of(0, 5)));
    }

    @Test
    void shouldThrowNotFoundOnGetInvalidId() {
        assertThrows(NotFoundException.class, () -> vehicleService.getVehicle(999L));
    }

    @Test
    void shouldThrowNotFoundOnUpdateInvalidId() {
        VehicleRequest request = new VehicleRequest("Focus", "Ford", 2018, "Cinza", "Hatch", "ZZZ1Z23", new BigDecimal("80000"));
        assertThrows(NotFoundException.class, () -> vehicleService.updateVehicle(999L, request));
    }

    @Test
    void patchShouldUpdatePriceAndStatus() {
        VehicleResponse created = vehicleService.createVehicle(
                new VehicleRequest("Civic", "Honda", 2021, "Azul", "Sedan", "GHI4J56", new BigDecimal("90000")));

        VehiclePatchRequest patch = new VehiclePatchRequest(null, null, null, null, null, null, new BigDecimal("100000"), false);
        VehicleResponse updated = vehicleService.patchVehicle(created.id(), patch);

        assertThat(updated.precoUsd()).isEqualByComparingTo(new BigDecimal("20000.00"));
        assertThat(updated.ativo()).isFalse();
    }

    @Test
    void softDeleteShouldRemoveFromActiveQueries() {
        VehicleResponse created = vehicleService.createVehicle(
                new VehicleRequest("Corolla", "Toyota", 2022, "Preto", "Sedan", "JKL7M89", new BigDecimal("150000")));

        vehicleService.softDelete(created.id());

        VehicleFilter filter = VehicleFilter.builder().build();
        var page = vehicleService.findVehicles(filter, PageRequest.of(0, 10));
        assertThat(page.content()).isEmpty();
    }

    @Test
    void updateShouldRejectDuplicatePlateOnDifferentId() {
        VehicleResponse v1 = vehicleService.createVehicle(
                new VehicleRequest("HRV", "Honda", 2024, "Branco", "SUV", "MNO1P23", new BigDecimal("200000")));
        VehicleResponse v2 = vehicleService.createVehicle(
                new VehicleRequest("Tracker", "Chevrolet", 2024, "Prata", "SUV", "QRS4T56", new BigDecimal("180000")));

        VehicleRequest updateRequest = new VehicleRequest("Tracker", "Chevrolet", 2024, "Prata", "SUV", "MNO1P23", new BigDecimal("180000"));

        assertThrows(BusinessException.class, () -> vehicleService.updateVehicle(v2.id(), updateRequest));
    }

    @Test
    void findVehiclesShouldDefaultToActiveTrue() {
        VehicleResponse active = vehicleService.createVehicle(
                new VehicleRequest("Pulse", "Fiat", 2024, "Vermelho", "SUV", "TUV8W90", new BigDecimal("120000")));
        VehicleResponse inactive = vehicleService.createVehicle(
                new VehicleRequest("Uno", "Fiat", 2010, "Branco", "Hatch", "XYZ1Z23", new BigDecimal("30000")));
        vehicleService.softDelete(inactive.id());

        VehicleFilter filter = VehicleFilter.builder().build();
        var page = vehicleService.findVehicles(filter, PageRequest.of(0, 10));

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().id()).isEqualTo(active.id());
    }

    @Test
    void findVehiclesShouldReturnInactiveWhenRequested() {
        VehicleResponse inactive = vehicleService.createVehicle(
                new VehicleRequest("Siena", "Fiat", 2012, "Prata", "Sedan", "AAA1B23", new BigDecimal("25000")));
        vehicleService.softDelete(inactive.id());

        VehicleFilter filter = VehicleFilter.builder().ativo(false).build();
        var page = vehicleService.findVehicles(filter, PageRequest.of(0, 5));

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().getFirst().ativo()).isFalse();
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

    @Test
    void updateVehicleShouldReplaceAllFields() {
        VehicleResponse created = vehicleService.createVehicle(
                new VehicleRequest("Gol", "VW", 2015, "Branco", "Hatch", "BBB1C23", new BigDecimal("40000")));

        VehicleRequest update = new VehicleRequest("Argo", "Fiat", 2022, "Vermelho", "Hatch premium", "CCC2D34", new BigDecimal("70000"));
        VehicleResponse updated = vehicleService.updateVehicle(created.id(), update);

        assertThat(updated.modelo()).isEqualTo("Argo");
        assertThat(updated.marca()).isEqualTo("Fiat");
        assertThat(updated.ano()).isEqualTo(2022);
        assertThat(updated.cor()).isEqualTo("Vermelho");
        assertThat(updated.descricao()).contains("premium");
        assertThat(updated.placa()).isEqualTo("CCC2D34");
        assertThat(updated.precoUsd()).isEqualByComparingTo(new BigDecimal("14000.00"));
    }

    @Test
    void patchVehicleShouldUpdateOptionalFieldsIncludingPlate() {
        VehicleResponse created = vehicleService.createVehicle(
                new VehicleRequest("HB20", "Hyundai", 2020, "Branco", "Hatch", "DDD3E45", new BigDecimal("60000")));

        VehiclePatchRequest patch = new VehiclePatchRequest(
                "HB20S", "Hyundai", 2021, "Preto", "Sedan compacto", "EEE4F56", new BigDecimal("65000"), true);

        VehicleResponse updated = vehicleService.patchVehicle(created.id(), patch);

        assertThat(updated.modelo()).isEqualTo("HB20S");
        assertThat(updated.marca()).isEqualTo("Hyundai");
        assertThat(updated.ano()).isEqualTo(2021);
        assertThat(updated.cor()).isEqualTo("Preto");
        assertThat(updated.descricao()).contains("Sedan");
        assertThat(updated.placa()).isEqualTo("EEE4F56");
        assertThat(updated.precoUsd()).isEqualByComparingTo(new BigDecimal("13000.00"));
        assertThat(updated.ativo()).isTrue();
    }

    @Test
    void findVehiclesShouldAllowValidPriceRange() {
        vehicleService.createVehicle(new VehicleRequest("Model Y", "Tesla", 2024, "Preto", "SUV", "FFF5G67", new BigDecimal("250000")));

        VehicleFilter filter = VehicleFilter.builder()
                .minPrecoUsd(new BigDecimal("20000"))
                .maxPrecoUsd(new BigDecimal("60000"))
                .build();

        var page = vehicleService.findVehicles(filter, PageRequest.of(0, 5));
        assertThat(page.content()).isNotEmpty();
    }
}
