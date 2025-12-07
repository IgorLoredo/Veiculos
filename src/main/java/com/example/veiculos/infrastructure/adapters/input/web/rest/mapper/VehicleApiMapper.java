package com.example.veiculos.infrastructure.adapters.input.web.rest.mapper;

import com.example.veiculos.application.command.VehiclePatchCommand;
import com.example.veiculos.application.command.VehicleUpsertCommand;
import com.example.veiculos.application.dto.BrandReport;
import com.example.veiculos.application.dto.PageResult;
import com.example.veiculos.application.dto.VehicleView;
import com.example.veiculos.application.query.VehicleSearchQuery;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.BrandReportItem;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.PagedResponse;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehiclePatchRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Component
public class VehicleApiMapper {

    public VehicleUpsertCommand toCommand(VehicleRequest request) {
        return new VehicleUpsertCommand(
                request.modelo(),
                request.marca(),
                request.ano(),
                request.cor(),
                request.descricao(),
                request.placa(),
                request.precoBrl()
        );
    }

    public VehiclePatchCommand toCommand(VehiclePatchRequest request) {
        return new VehiclePatchCommand(
                request.modelo(),
                request.marca(),
                request.ano(),
                request.cor(),
                request.descricao(),
                request.placa(),
                request.precoBrl(),
                request.ativo()
        );
    }

    public VehicleSearchQuery toQuery(Optional<String> marca,
                                      Optional<Integer> ano,
                                      Optional<String> cor,
                                      Optional<BigDecimal> minPreco,
                                      Optional<BigDecimal> maxPreco,
                                      Optional<Boolean> ativo) {
        return VehicleSearchQuery.builder()
                .marca(marca.orElse(null))
                .ano(ano.orElse(null))
                .cor(cor.orElse(null))
                .minPrecoBrl(minPreco.orElse(null))
                .maxPrecoBrl(maxPreco.orElse(null))
                .ativo(ativo.orElse(null))
                .build();
    }

    public VehicleResponse toResponse(VehicleView view) {
        return new VehicleResponse(
                view.id(),
                view.modelo(),
                view.marca(),
                view.ano(),
                view.cor(),
                view.descricao(),
                view.placa(),
                view.precoUsd(),
                view.precoBrl(),
                view.ativo(),
                view.criadoEm(),
                view.atualizadoEm()
        );
    }

    public PagedResponse<VehicleResponse> toPagedResponse(PageResult<VehicleView> page) {
        List<VehicleResponse> content = page.content().stream()
                .map(this::toResponse)
                .toList();
        return new PagedResponse<>(
                content,
                page.page(),
                page.size(),
                page.totalElements(),
                page.totalPages(),
                page.sorted()
        );
    }

    public List<BrandReportItem> toReportItems(List<BrandReport> reports) {
        return reports.stream()
                .map(this::toReportItem)
                .toList();
    }

    public BrandReportItem toReportItem(BrandReport report) {
        return new BrandReportItem(report.marca(), report.quantidade());
    }
}
