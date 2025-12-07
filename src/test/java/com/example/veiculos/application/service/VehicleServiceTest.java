package com.example.veiculos.application.service;

import com.example.veiculos.api.dto.PagedResponse;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.application.mapper.VehicleMapper;
import com.example.veiculos.application.port.out.CurrencyPort;
import com.example.veiculos.application.port.out.VehicleRepositoryPort;
import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.core.exception.BusinessException;
import com.example.veiculos.core.exception.NotFoundException;
import com.example.veiculos.domain.model.Vehicle;
import com.example.veiculos.domain.model.valueobjects.Placa;
import com.example.veiculos.domain.model.valueobjects.Preco;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class VehicleServiceTest {

    @Mock
    private VehicleRepositoryPort repository;

    @Mock
    private CurrencyPort currencyPort;

    private VehicleMapper vehicleMapper = Mappers.getMapper(VehicleMapper.class);

    @InjectMocks
    private VehicleService vehicleService;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        vehicleService = new VehicleService(repository, currencyPort, vehicleMapper);
        given(currencyPort.getUsdBrlRate()).willReturn(new BigDecimal("5.00"));
        given(currencyPort.convertBrlToUsd(any(BigDecimal.class), any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .divide((BigDecimal) inv.getArgument(1), 2, java.math.RoundingMode.HALF_UP));
        given(currencyPort.convertUsdToBrl(any(BigDecimal.class), any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .multiply((BigDecimal) inv.getArgument(1))
                        .setScale(2, java.math.RoundingMode.HALF_UP));
    }

    @Test
    void shouldListWithFilter() {
        Vehicle vehicle = sampleVehicle(1L, "ABC1D23");
        Pageable pageable = PageRequest.of(0, 10);
        Page<Vehicle> page = new PageImpl<>(List.of(vehicle), pageable, 1);
        given(repository.findAllByFilter(any(VehicleFilter.class), eq(pageable))).willReturn(page);

        PagedResponse<VehicleResponse> result = vehicleService.findVehicles(VehicleFilter.builder().build(), pageable);

        assertThat(result.content()).hasSize(1);
    }

    @Test
    void shouldThrowOnMinGreaterThanMax() {
        VehicleFilter filter = VehicleFilter.builder()
                .minPrecoUsd(new BigDecimal("10"))
                .maxPrecoUsd(new BigDecimal("5"))
                .build();
        assertThatThrownBy(() -> vehicleService.findVehicles(filter, PageRequest.of(0, 5)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldGetVehicle() {
        Vehicle vehicle = sampleVehicle(1L, "ABC1D23");
        given(repository.findByIdAndAtivoTrue(1L)).willReturn(Optional.of(vehicle));

        VehicleResponse response = vehicleService.getVehicle(1L);

        assertThat(response.id()).isEqualTo(1L);
    }

    @Test
    void shouldThrowNotFoundWhenMissing() {
        given(repository.findByIdAndAtivoTrue(anyLong())).willReturn(Optional.empty());
        assertThatThrownBy(() -> vehicleService.getVehicle(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void shouldCreateVehicle() {
        VehicleRequest request = new VehicleRequest("Civic", "Honda", 2024, "Azul", "Sedan", "ABC1D23", new BigDecimal("100000"));
        Vehicle saved = sampleVehicle(1L, "ABC1D23");
        given(repository.existsByPlaca("ABC1D23")).willReturn(false);
        given(repository.save(any(Vehicle.class))).willReturn(saved);

        VehicleResponse response = vehicleService.createVehicle(request);

        assertThat(response.id()).isEqualTo(1L);
        verify(repository).save(any(Vehicle.class));
    }

    @Test
    void shouldNotCreateWhenPlateExists() {
        VehicleRequest request = new VehicleRequest("Civic", "Honda", 2024, "Azul", "Sedan", "ABC1D23", new BigDecimal("100000"));
        given(repository.existsByPlaca("ABC1D23")).willReturn(true);
        assertThatThrownBy(() -> vehicleService.createVehicle(request))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldUpdateVehicle() {
        Vehicle existing = sampleVehicle(1L, "ABC1D23");
        VehicleRequest request = new VehicleRequest("Civic", "Honda", 2024, "Azul", "Sedan", "ABC1D23", new BigDecimal("120000"));
        given(repository.findByIdAndAtivoTrue(1L)).willReturn(Optional.of(existing));
        given(repository.existsByPlacaAndIdNot("ABC1D23", 1L)).willReturn(false);
        given(repository.save(any(Vehicle.class))).willReturn(existing);

        VehicleResponse response = vehicleService.updateVehicle(1L, request);

        assertThat(response.modelo()).isEqualTo("Civic");
        verify(repository).save(existing);
    }

    @Test
    void shouldPatchVehicle() {
        Vehicle existing = sampleVehicle(1L, "ABC1D23");
        given(repository.findById(1L)).willReturn(Optional.of(existing));
        given(repository.save(any(Vehicle.class))).willReturn(existing);

        VehiclePatchRequest patch = new VehiclePatchRequest(null, null, null, "Preto", null, null, null, null);
        VehicleResponse response = vehicleService.patchVehicle(1L, patch);

        assertThat(response.cor()).isEqualTo("Preto");
    }

    @Test
    void shouldRejectEmptyPatch() {
        VehiclePatchRequest patch = new VehiclePatchRequest(null, null, null, null, null, null, null, null);
        given(repository.findById(1L)).willReturn(Optional.of(sampleVehicle(1L, "ABC1D23")));

        assertThatThrownBy(() -> vehicleService.patchVehicle(1L, patch))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void shouldSoftDelete() {
        Vehicle existing = sampleVehicle(1L, "ABC1D23");
        given(repository.findByIdAndAtivoTrue(1L)).willReturn(Optional.of(existing));

        vehicleService.softDelete(1L);

        assertThat(existing.getAtivo()).isFalse();
        verify(repository, times(1)).save(existing);
    }

    @Test
    void shouldReportByMarca() {
        given(repository.aggregateByMarca()).willReturn(List.of());
        vehicleService.reportByMarca();
        verify(repository).aggregateByMarca();
    }

    private Vehicle sampleVehicle(Long id, String plate) {
        return Vehicle.builder()
                .id(id)
                .modelo("Modelo")
                .marca("Marca")
                .ano(2024)
                .cor("Prata")
                .descricao("Desc")
                .placa(Placa.of(plate))
                .preco(Preco.usd(new BigDecimal("10000")))
                .ativo(true)
                .build();
    }
}
