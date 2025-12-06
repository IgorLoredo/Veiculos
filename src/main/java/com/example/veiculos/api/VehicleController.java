package com.example.veiculos.api;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.api.dto.PagedResponse;
import com.example.veiculos.api.dto.VehicleFilter;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.service.CurrencyService;
import com.example.veiculos.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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
public class VehicleController {

    private final VehicleService vehicleService;
    private final CurrencyService currencyService;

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
        return vehicleService.getVehicle(id);
    }

    @GetMapping("/relatorios/por-marca")
    public List<BrandReportItem> reportPorMarca() {
        return vehicleService.reportByMarca();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        return vehicleService.createVehicle(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        return vehicleService.updateVehicle(id, request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse patch(@PathVariable Long id, @Valid @RequestBody VehiclePatchRequest request) {
        return vehicleService.patchVehicle(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        vehicleService.softDelete(id);
    }
}
