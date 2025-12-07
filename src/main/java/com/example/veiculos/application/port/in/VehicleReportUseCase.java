package com.example.veiculos.application.port.in;

import com.example.veiculos.application.dto.BrandReport;

import java.util.List;

/**
 * Entrada dedicada para casos de uso de relatórios de veículos.
 */
public interface VehicleReportUseCase {
    List<BrandReport> reportByMarca();
}
