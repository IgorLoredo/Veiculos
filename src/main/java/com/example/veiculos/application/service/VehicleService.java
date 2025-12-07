package com.example.veiculos.application.service;

import com.example.veiculos.application.command.VehiclePatchCommand;
import com.example.veiculos.application.command.VehicleUpsertCommand;
import com.example.veiculos.application.dto.BrandReport;
import com.example.veiculos.application.dto.PageResult;
import com.example.veiculos.application.dto.VehicleView;
import com.example.veiculos.application.mapper.VehicleMapper;
import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.application.query.VehicleSearchQuery;
import com.example.veiculos.core.domain.exception.BusinessException;
import com.example.veiculos.core.domain.exception.NotFoundException;
import com.example.veiculos.core.domain.model.Vehicle;
import com.example.veiculos.core.ports.in.VehicleReportUseCase;
import com.example.veiculos.core.ports.in.VehicleUseCase;
import com.example.veiculos.core.ports.out.CurrencyPort;
import com.example.veiculos.core.ports.out.VehicleRepositoryPort;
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
public class VehicleService implements VehicleUseCase, VehicleReportUseCase {

    private final VehicleRepositoryPort repository;
    private final CurrencyPort currencyPort;
    private final VehicleMapper vehicleMapper;

    @Override
    public PageResult<VehicleView> findVehicles(VehicleSearchQuery query, Pageable pageable) {
        if (query.minPrecoBrlOpt().isPresent() && query.maxPrecoBrlOpt().isPresent()
                && query.minPrecoBrlOpt().get().compareTo(query.maxPrecoBrlOpt().get()) > 0) {
            throw new BusinessException("Intervalo de preco invalido");
        }
        BigDecimal rate = currencyPort.getUsdBrlRate();
        VehicleFilter filter = toRepositoryFilter(query, rate);
        log.debug("Finding vehicles page={} size={} filterMarcaPresent={} filterAnoPresent={} filterCorPresent={}",
                pageable.getPageNumber(), pageable.getPageSize(),
                filter.marcaOpt().isPresent(), filter.anoOpt().isPresent(), filter.corOpt().isPresent());
        Page<VehicleView> page = repository.findAllByFilter(filter, pageable)
                .map(vehicle -> toView(vehicle, rate));
        return PageResult.from(page);
    }

    @Override
    public VehicleView getVehicle(Long id) {
        log.debug("Fetching vehicle id={}", id);
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Vehicle vehicle = repository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));
        return toView(vehicle, rate);
    }

    @Override
    @Transactional
    public VehicleView createVehicle(VehicleUpsertCommand command) {
        log.info("Creating vehicle model={} brand={}", command.modelo(), command.marca());
        BigDecimal rate = currencyPort.getUsdBrlRate();
        validatePlate(command.placa(), null);
        BigDecimal usd = currencyPort.convertBrlToUsd(command.precoBrl(), rate);
        Vehicle vehicle = vehicleMapper.toEntity(command, usd);
        Vehicle saved = repository.save(vehicle);
        return toView(saved, rate);
    }

    @Override
    @Transactional
    public VehicleView updateVehicle(Long id, VehicleUpsertCommand command) {
        log.info("Updating vehicle id={} model={} brand={}", id, command.modelo(), command.marca());
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Vehicle existing = repository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));
        validatePlate(command.placa(), id);
        BigDecimal usd = currencyPort.convertBrlToUsd(command.precoBrl(), rate);
        existing.setModelo(command.modelo());
        existing.setMarca(command.marca());
        existing.setAno(command.ano());
        existing.setCor(command.cor());
        existing.setDescricao(command.descricao());
        existing.setPlaca(command.placa().toUpperCase());
        existing.setPrecoUsd(usd);
        Vehicle saved = repository.save(existing);
        return toView(saved, rate);
    }

    @Override
    @Transactional
    public VehicleView patchVehicle(Long id, VehiclePatchCommand command) {
        log.info("Patching vehicle id={} fieldsProvided=true", id);
        BigDecimal rate = currencyPort.getUsdBrlRate();
        Vehicle existing = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));

        if (allFieldsNull(command)) {
            throw new BusinessException("Nenhum campo para atualizar");
        }

        if (command.placa() != null) {
            validatePlate(command.placa(), id);
            existing.setPlaca(command.placa().toUpperCase());
        }
        if (command.modelo() != null) {
            existing.setModelo(command.modelo());
        }
        if (command.marca() != null) {
            existing.setMarca(command.marca());
        }
        if (command.ano() != null) {
            existing.setAno(command.ano());
        }
        if (command.cor() != null) {
            existing.setCor(command.cor());
        }
        if (command.descricao() != null) {
            existing.setDescricao(command.descricao());
        }
        if (command.precoBrl() != null) {
            existing.setPrecoUsd(currencyPort.convertBrlToUsd(command.precoBrl(), rate));
        }
        if (command.ativo() != null) {
            existing.setAtivo(command.ativo());
        }
        Vehicle saved = repository.save(existing);
        return toView(saved, rate);
    }

    @Override
    @Transactional
    public void softDelete(Long id) {
        log.info("Soft deleting vehicle id={}", id);
        Vehicle existing = repository.findByIdAndAtivoTrue(id)
                .orElseThrow(() -> new NotFoundException("Veiculo nao encontrado"));
        existing.setAtivo(false);
        repository.save(existing);
    }

    @Override
    public List<BrandReport> reportByMarca() {
        log.info("Aggregating vehicles by marca");
        return repository.aggregateByMarca();
    }

    private VehicleFilter toRepositoryFilter(VehicleSearchQuery query, BigDecimal rate) {
        return VehicleFilter.builder()
                .marca(query.marca())
                .ano(query.ano())
                .cor(query.cor())
                .minPrecoUsd(query.minPrecoBrlOpt().map(value -> currencyPort.convertBrlToUsd(value, rate)).orElse(null))
                .maxPrecoUsd(query.maxPrecoBrlOpt().map(value -> currencyPort.convertBrlToUsd(value, rate)).orElse(null))
                .ativo(query.ativo())
                .build();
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

    private boolean allFieldsNull(VehiclePatchCommand command) {
        return command.modelo() == null &&
                command.marca() == null &&
                command.ano() == null &&
                command.cor() == null &&
                command.descricao() == null &&
                command.placa() == null &&
                command.precoBrl() == null &&
                command.ativo() == null;
    }

    private VehicleView toView(Vehicle vehicle, BigDecimal rate) {
        return vehicleMapper.toView(vehicle, rate, currencyPort);
    }
}
