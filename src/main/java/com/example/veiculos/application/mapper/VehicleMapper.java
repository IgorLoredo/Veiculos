package com.example.veiculos.application.mapper;

import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.application.port.out.CurrencyPort;
import com.example.veiculos.domain.model.Vehicle;
import com.example.veiculos.domain.model.valueobjects.Placa;
import com.example.veiculos.domain.model.valueobjects.Preco;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.math.BigDecimal;

@Mapper(componentModel = "spring", imports = {Preco.class, Placa.class})
public interface VehicleMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ativo", constant = "true")
    @Mapping(target = "preco", expression = "java(Preco.usd(precoUsd))")
    @Mapping(target = "placa", expression = "java(Placa.of(request.placa()))")
    @Mapping(target = "criadoEm", ignore = true)
    @Mapping(target = "atualizadoEm", ignore = true)
    Vehicle toEntity(VehicleRequest request, BigDecimal precoUsd);

    @Mapping(target = "placa", expression = "java(vehicle.getPlaca().getValor())")
    @Mapping(target = "precoUsd", expression = "java(vehicle.getPreco().getValor())")
    @Mapping(target = "precoBrl", expression = "java(currencyPort.convertUsdToBrl(vehicle.getPreco().getValor(), rate))")
    VehicleResponse toResponse(Vehicle vehicle, @Context BigDecimal rate, @Context CurrencyPort currencyPort);
}
