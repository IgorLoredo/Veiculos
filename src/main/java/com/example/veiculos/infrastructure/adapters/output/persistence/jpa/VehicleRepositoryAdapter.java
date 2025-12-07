package com.example.veiculos.infrastructure.adapters.output.persistence.jpa;

import com.example.veiculos.application.dto.BrandReport;
import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.core.domain.model.Vehicle;
import com.example.veiculos.core.ports.out.VehicleRepositoryPort;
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
        return repository.existsByPlaca(placa.toUpperCase());
    }

    @Override
    public boolean existsByPlacaAndIdNot(String placa, Long id) {
        return repository.existsByPlacaAndIdNot(placa.toUpperCase(), id);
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
    public List<BrandReport> aggregateByMarca() {
        return repository.aggregateByMarca().stream()
                .map(item -> new BrandReport(item.getMarca(), item.getQuantidade()))
                .toList();
    }
}
