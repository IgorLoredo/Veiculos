package com.example.veiculos.application.port.out;

import com.example.veiculos.application.dto.BrandReport;
import com.example.veiculos.application.query.VehicleFilter;
import com.example.veiculos.domain.model.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface VehicleRepositoryPort {
    boolean existsByPlaca(String placa);
    boolean existsByPlacaAndIdNot(String placa, Long id);
    Optional<Vehicle> findByIdAndAtivoTrue(Long id);
    Optional<Vehicle> findById(Long id);
    Vehicle save(Vehicle vehicle);
    Page<Vehicle> findAllByFilter(VehicleFilter filter, Pageable pageable);
    List<BrandReport> aggregateByMarca();
}
