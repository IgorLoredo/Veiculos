package com.example.veiculos.infrastructure.adapters.input.web.rest;

import com.example.veiculos.application.dto.PageResult;
import com.example.veiculos.application.dto.VehicleView;
import com.example.veiculos.core.ports.in.VehicleReportUseCase;
import com.example.veiculos.core.ports.in.VehicleUseCase;
import com.example.veiculos.application.query.VehicleSearchQuery;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.BrandReportItem;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.PagedResponse;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehiclePatchRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleResponse;
import com.example.veiculos.infrastructure.adapters.input.web.rest.mapper.VehicleApiMapper;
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
    private final VehicleApiMapper vehicleApiMapper;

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
        VehicleSearchQuery query = vehicleApiMapper.toQuery(marca, ano, cor, minPreco, maxPreco, ativo);
        PageResult<VehicleView> result = vehicleService.findVehicles(query, pageable);
        return vehicleApiMapper.toPagedResponse(result);
    }

    @GetMapping("/{id}")
    public VehicleResponse detail(@PathVariable Long id) {
        log.info("Get vehicle detail id={}", id);
        return vehicleApiMapper.toResponse(vehicleService.getVehicle(id));
    }

    @GetMapping("/relatorios/por-marca")
    public List<BrandReportItem> reportPorMarca() {
        log.info("Generate report by marca");
        return vehicleApiMapper.toReportItems(vehicleReportUseCase.reportByMarca());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        log.info("Create vehicle model={} brand={}", request.modelo(), request.marca());
        return vehicleApiMapper.toResponse(vehicleService.createVehicle(vehicleApiMapper.toCommand(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        log.info("Update vehicle id={} model={} brand={}", id, request.modelo(), request.marca());
        return vehicleApiMapper.toResponse(vehicleService.updateVehicle(id, vehicleApiMapper.toCommand(request)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public VehicleResponse patch(@PathVariable Long id, @Valid @RequestBody VehiclePatchRequest request) {
        log.info("Patch vehicle id={} fieldsProvided=true", id);
        return vehicleApiMapper.toResponse(vehicleService.patchVehicle(id, vehicleApiMapper.toCommand(request)));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        log.info("Soft delete vehicle id={}", id);
        vehicleService.softDelete(id);
    }
}
