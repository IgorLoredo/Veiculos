package com.example.veiculos.application.mapper;

import com.example.veiculos.application.command.VehicleUpsertCommand;
import com.example.veiculos.application.dto.VehicleView;
import com.example.veiculos.application.port.out.CurrencyPort;
import com.example.veiculos.domain.model.Vehicle;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;

@Mapper(componentModel = "spring")
public interface VehicleMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ativo", constant = "true")
    @Mapping(target = "precoUsd", source = "precoUsd")
    @Mapping(target = "placa", expression = "java(request.placa().toUpperCase())")
    @Mapping(target = "criadoEm", ignore = true)
    @Mapping(target = "atualizadoEm", ignore = true)
    Vehicle toEntity(VehicleUpsertCommand request, BigDecimal precoUsd);

    @Mapping(target = "precoBrl", expression = "java(currencyPort.convertUsdToBrl(vehicle.getPrecoUsd(), rate))")
    VehicleView toView(Vehicle vehicle, @Context BigDecimal rate, @Context CurrencyPort currencyPort);
}
