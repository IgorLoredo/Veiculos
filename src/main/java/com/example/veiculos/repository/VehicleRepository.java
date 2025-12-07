package com.example.veiculos.repository;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.domain.model.Vehicle;
import com.example.veiculos.domain.model.valueobjects.Placa;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {

    boolean existsByPlaca(Placa placa);

    boolean existsByPlacaAndIdNot(Placa placa, Long id);

    Optional<Vehicle> findByIdAndAtivoTrue(Long id);

    List<Vehicle> findAll(Specification<Vehicle> specification);

    @Query("select new com.example.veiculos.api.dto.BrandReportItem(v.marca, count(v)) from Vehicle v where v.ativo = true group by v.marca order by count(v) desc")
    List<BrandReportItem> aggregateByMarca();
}
