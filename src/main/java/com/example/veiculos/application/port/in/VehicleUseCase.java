package com.example.veiculos.application.port.in;

import com.example.veiculos.application.command.VehiclePatchCommand;
import com.example.veiculos.application.command.VehicleUpsertCommand;
import com.example.veiculos.application.dto.BrandReport;
import com.example.veiculos.application.dto.PageResult;
import com.example.veiculos.application.dto.VehicleView;
import com.example.veiculos.application.query.VehicleSearchQuery;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface VehicleUseCase {
    PageResult<VehicleView> findVehicles(VehicleSearchQuery filter, Pageable pageable);
    VehicleView getVehicle(Long id);
    VehicleView createVehicle(VehicleUpsertCommand command);
    VehicleView updateVehicle(Long id, VehicleUpsertCommand command);
    VehicleView patchVehicle(Long id, VehiclePatchCommand command);
    void softDelete(Long id);
    List<BrandReport> reportByMarca();
}
