package com.example.veiculos.service;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.api.dto.PagedResponse;
import com.example.veiculos.api.dto.VehicleFilter;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.application.port.in.VehicleUseCase;
import com.example.veiculos.application.port.out.CurrencyPort;
import com.example.veiculos.application.port.out.VehicleRepositoryPort;
import com.example.veiculos.core.exception.BusinessException;
import com.example.veiculos.core.exception.NotFoundException;
import com.example.veiculos.domain.Vehicle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class VehicleService implements VehicleUseCase {

    private final VehicleRepositoryPort repository;
    private final CurrencyPort currencyPort;

    public PagedResponse<VehicleResponse> findVehicles(VehicleFilter filter, Pageable pageable) {
        if (filter.minPrecoUsdOpt().isPresent() && filter.maxPrecoUsdOpt().isPresent()
                && filter.minPrecoUsdOpt().get().compareTo(filter.maxPrecoUsdOpt().get()) > 0) {
            throw new BusinessException("Intervalo de preco invalido");
        }
        log.debug("Finding vehicles page={} size={} filterMarcaPresent={} filterAnoPresent={} filterCorPresent={}",
                pageable.getPageNumber(), pageable.getPageSize(),
                filter.marcaOpt().isPresent(), filter.anoOpt().isPresent(), filter.corOpt().isPresent());
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Page<VehicleResponse> page = repository.findAllByFilter(filter, pageable)
                .map(vehicle -> toResponse(vehicle, rate));
        return PagedResponse.from(page);
    }

    public VehicleResponse getVehicle(Long id) {
        log.debug("Fetching vehicle id={}", id);
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Vehicle vehicle = repository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));
        return toResponse(vehicle, rate);
    }

    @Transactional
    public VehicleResponse createVehicle(VehicleRequest request) {
        log.info("Creating vehicle model={} brand={}", request.modelo(), request.marca());
        BigDecimal rate = currencyPort.getUsdBrlRate();
        validatePlate(request.placa(), null);
        BigDecimal usd = currencyPort.convertBrlToUsd(request.precoBrl(), rate);
        Vehicle vehicle = Vehicle.builder()
                .modelo(request.modelo())
                .marca(request.marca())
                .ano(request.ano())
                .cor(request.cor())
                .descricao(request.descricao())
                .placa(request.placa().toUpperCase())
                .precoUsd(usd)
                .ativo(true)
                .build();
        Vehicle saved = repository.save(vehicle);
        return toResponse(saved, rate);
    }

    @Transactional
    public VehicleResponse updateVehicle(Long id, VehicleRequest request) {
        log.info("Updating vehicle id={} model={} brand={}", id, request.modelo(), request.marca());
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Vehicle existing = repository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));
        validatePlate(request.placa(), id);
        BigDecimal usd = currencyPort.convertBrlToUsd(request.precoBrl(), rate);
        existing.setModelo(request.modelo());
        existing.setMarca(request.marca());
        existing.setAno(request.ano());
        existing.setCor(request.cor());
        existing.setDescricao(request.descricao());
        existing.setPlaca(request.placa().toUpperCase());
        existing.setPrecoUsd(usd);
        Vehicle saved = repository.save(existing);
        return toResponse(saved, rate);
    }

    @Transactional
    public VehicleResponse patchVehicle(Long id, VehiclePatchRequest request) {
        log.info("Patching vehicle id={} fieldsProvided=true", id);
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Vehicle existing = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));

        if (allFieldsNull(request)) {
            throw new BusinessException("Nenhum campo para atualizar");
        }

        if (request.placa() != null) {
            validatePlate(request.placa(), id);
            existing.setPlaca(request.placa().toUpperCase());
        }
        if (request.modelo() != null) {
            existing.setModelo(request.modelo());
        }
        if (request.marca() != null) {
            existing.setMarca(request.marca());
        }
        if (request.ano() != null) {
            existing.setAno(request.ano());
        }
        if (request.cor() != null) {
            existing.setCor(request.cor());
        }
        if (request.descricao() != null) {
            existing.setDescricao(request.descricao());
        }
        if (request.precoBrl() != null) {
            existing.setPrecoUsd(currencyPort.convertBrlToUsd(request.precoBrl(), rate));
        }
        if (request.ativo() != null) {
            existing.setAtivo(request.ativo());
        }
        Vehicle saved = repository.save(existing);
        return toResponse(saved, rate);
    }

    @Transactional
    public void softDelete(Long id) {
        log.info("Soft deleting vehicle id={}", id);
        Vehicle existing = repository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));
        existing.setAtivo(false);
        repository.save(existing);
    }

    public List<BrandReportItem> reportByMarca() {
        log.info("Aggregating vehicles by marca");
        return repository.aggregateByMarca();
    }

    private void validatePlate(String plate, Long idToIgnore) {
        String normalized = plate.toUpperCase();
        boolean exists = idToIgnore == null
                ? repository.existsByPlaca(normalized)
                : repository.existsByPlacaAndIdNot(normalized, idToIgnore);
        if (exists) {
            throw new BusinessException("Placa ja cadastrada");
        }
    }

    private boolean allFieldsNull(VehiclePatchRequest request) {
        return request.modelo() == null &&
                request.marca() == null &&
                request.ano() == null &&
                request.cor() == null &&
                request.descricao() == null &&
                request.placa() == null &&
                request.precoBrl() == null &&
                request.ativo() == null;
    }

    private VehicleResponse toResponse(Vehicle vehicle, BigDecimal rate) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getModelo(),
                vehicle.getMarca(),
                vehicle.getAno(),
                vehicle.getCor(),
                vehicle.getDescricao(),
                vehicle.getPlaca(),
                vehicle.getPrecoUsd(),
                currencyPort.convertUsdToBrl(vehicle.getPrecoUsd(), rate),
                vehicle.getAtivo(),
                vehicle.getCriadoEm(),
                vehicle.getAtualizadoEm()
        );
    }
}
