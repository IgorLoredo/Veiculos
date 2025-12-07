package com.example.veiculos.repository;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.application.port.out.VehicleRepositoryPort;
import com.example.veiculos.domain.model.Vehicle;
import com.example.veiculos.domain.model.valueobjects.Placa;
import com.example.veiculos.repository.VehicleSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class VehicleRepositoryAdapter implements VehicleRepositoryPort {

    private final VehicleRepository repository;

    public VehicleRepositoryAdapter(VehicleRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByPlaca(String placa) {
        return repository.existsByPlaca(Placa.of(placa));
    }

    @Override
    public boolean existsByPlacaAndIdNot(String placa, Long id) {
        return repository.existsByPlacaAndIdNot(Placa.of(placa), id);
    }

    @Override
    public Optional<Vehicle> findByIdAndAtivoTrue(Long id) {
        return repository.findByIdAndAtivoTrue(id);
    }

    @Override
    public Optional<Vehicle> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        return repository.save(vehicle);
    }

    @Override
    public Page<Vehicle> findAllByFilter(VehicleFilter filter, Pageable pageable) {
        return repository.findAll(VehicleSpecifications.build(filter), pageable);
    }

    @Override
    public List<BrandReportItem> aggregateByMarca() {
        return repository.aggregateByMarca();
    }
}
