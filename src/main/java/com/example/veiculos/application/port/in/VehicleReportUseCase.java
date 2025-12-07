package com.example.veiculos.application.port.in;

import com.example.veiculos.api.dto.BrandReportItem;

import java.util.List;

/**
 * Entrada dedicada para casos de uso de relatórios de veículos.
 */
public interface VehicleReportUseCase {
    List<BrandReportItem> reportByMarca();
}
