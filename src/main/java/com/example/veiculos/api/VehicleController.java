package com.example.veiculos.api;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.api.dto.PagedResponse;
import com.example.veiculos.application.model.VehicleFilter;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.application.port.in.VehicleReportUseCase;
import com.example.veiculos.application.port.in.VehicleUseCase;
import com.example.veiculos.application.port.out.CurrencyPort;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/veiculos")
@RequiredArgsConstructor
@Slf4j
public class VehicleController {

    private final VehicleUseCase vehicleService;
    private final VehicleReportUseCase vehicleReportUseCase;
    private final CurrencyPort currencyService;

    @GetMapping
    public PagedResponse<VehicleResponse> list(
            @RequestParam Optional<String> marca,
            @RequestParam Optional<Integer> ano,
            @RequestParam Optional<String> cor,
            @RequestParam Optional<BigDecimal> minPreco,
            @RequestParam Optional<BigDecimal> maxPreco,
            @RequestParam Optional<Boolean> ativo,
            @PageableDefault(sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        log.info("List vehicles page={} size={} filtersProvided={}",
                pageable.getPageNumber(), pageable.getPageSize(),
                marca.isPresent() || ano.isPresent() || cor.isPresent() || minPreco.isPresent() || maxPreco.isPresent() || ativo.isPresent());
        VehicleFilter filter = VehicleFilter.builder()
                .marca(marca.orElse(null))
                .ano(ano.orElse(null))
                .cor(cor.orElse(null))
                .minPrecoUsd(minPreco.map(currencyService::convertBrlToUsd).orElse(null))
                .maxPrecoUsd(maxPreco.map(currencyService::convertBrlToUsd).orElse(null))
                .ativo(ativo.orElse(null))
                .build();
        return vehicleService.findVehicles(filter, pageable);
    }

    @GetMapping("/{id}")
    public VehicleResponse detail(@PathVariable Long id) {
        log.info("Get vehicle detail id={}", id);
        return vehicleService.getVehicle(id);
    }

    @GetMapping("/relatorios/por-marca")
    public List<BrandReportItem> reportPorMarca() {
        log.info("Generate report by marca");
        return vehicleReportUseCase.reportByMarca();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        log.info("Create vehicle model={} brand={}", request.modelo(), request.marca());
        return vehicleService.createVehicle(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        log.info("Update vehicle id={} model={} brand={}", id, request.modelo(), request.marca());
        return vehicleService.updateVehicle(id, request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse patch(@PathVariable Long id, @Valid @RequestBody VehiclePatchRequest request) {
        log.info("Patch vehicle id={} fieldsProvided=true", id);
        return vehicleService.patchVehicle(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        log.info("Soft delete vehicle id={}", id);
        vehicleService.softDelete(id);
    }
}
