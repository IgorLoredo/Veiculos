package com.example.veiculos.application.port.in;

import com.example.veiculos.api.dto.BrandReportItem;
import com.example.veiculos.api.dto.PagedResponse;
import com.example.veiculos.application.model.VehicleFilter;
import com.example.veiculos.api.dto.VehiclePatchRequest;
import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface VehicleUseCase {
    PagedResponse<VehicleResponse> findVehicles(VehicleFilter filter, Pageable pageable);
    VehicleResponse getVehicle(Long id);
    VehicleResponse createVehicle(VehicleRequest request);
    VehicleResponse updateVehicle(Long id, VehicleRequest request);
    VehicleResponse patchVehicle(Long id, VehiclePatchRequest request);
    void softDelete(Long id);
    List<BrandReportItem> reportByMarca();
}
