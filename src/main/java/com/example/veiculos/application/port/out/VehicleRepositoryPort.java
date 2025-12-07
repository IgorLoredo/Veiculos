package com.example.veiculos.application.port.out;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.domain.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

public interface VehicleRepositoryPort {
    boolean existsByPlaca(String placa);
    boolean existsByPlacaAndIdNot(String placa, Long id);
    Optional<Vehicle> findByIdAndAtivoTrue(Long id);
    Optional<Vehicle> findById(Long id);
    Vehicle save(Vehicle vehicle);
    Page<Vehicle> findAll(Specification<Vehicle> specification, Pageable pageable);
    List<BrandReportItem> aggregateByMarca();
}
