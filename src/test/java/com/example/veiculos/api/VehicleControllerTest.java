package com.example.veiculos.api;

import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleRequest;
import com.example.veiculos.application.command.VehicleUpsertCommand;
import com.example.veiculos.core.ports.in.VehicleUseCase;
import com.example.veiculos.core.ports.out.CurrencyPort;
import com.example.veiculos.infrastructure.adapters.output.persistence.jpa.VehicleRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase
class VehicleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private VehicleUseCase vehicleService;

    @MockBean
    private CurrencyPort currencyService;

    @BeforeEach
    void setup() {
        vehicleRepository.deleteAll();
        given(currencyService.getUsdBrlRate()).willReturn(new BigDecimal("5.00"));
        given(currencyService.convertUsdToBrl(any(BigDecimal.class), any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .multiply((BigDecimal) inv.getArgument(1))
                        .setScale(2, RoundingMode.HALF_UP));
        given(currencyService.convertBrlToUsd(any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .divide(new BigDecimal("5.00"), 2, RoundingMode.HALF_UP));
        given(currencyService.convertBrlToUsd(any(BigDecimal.class), any(BigDecimal.class)))
                .willAnswer(inv -> ((BigDecimal) inv.getArgument(0))
                        .divide((BigDecimal) inv.getArgument(1), 2, RoundingMode.HALF_UP));
    }

    @Test
    void shouldReturn401WhenNoToken() throws Exception {
        mockMvc.perform(get("/veiculos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void shouldReturn403ForUserPostingVehicle() throws Exception {
        VehicleRequest request = new VehicleRequest("Onix", "Chevrolet", 2023, "Prata", "Hatch", "JKL5M67", new BigDecimal("80000"));
        mockMvc.perform(post("/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void shouldReturn409WhenDuplicatePlate() throws Exception {
        VehicleRequest request = new VehicleRequest("Pulse", "Fiat", 2024, "Vermelha", "SUV", "MNO6P78", new BigDecimal("120000"));
        vehicleService.createVehicle(toCommand(request));

        mockMvc.perform(post("/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Placa")));
    }

    @Test
    @WithMockUser(username = "user", roles = {"USER"})
    void shouldListWithPaginationAndFilters() throws Exception {
        vehicleService.createVehicle(toCommand(new VehicleRequest("Compass", "Jeep", 2024, "Preto", "SUV", "PLQ1R23", new BigDecimal("180000"))));
        mockMvc.perform(get("/veiculos?marca=Jeep&page=0&size=5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].marca").value("Jeep"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    void loginShouldReturnToken() throws Exception {
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(header().string("Content-Type", containsString("application/json")));
    }

    @Test
    void shouldReturn401WithoutTokenOnList() throws Exception {
        mockMvc.perform(get("/veiculos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin", roles = {"ADMIN"})
    void shouldReturn400OnInvalidPayload() throws Exception {
        String invalidPayload = """
                {
                  "modelo": "City"
                }
                """;
        mockMvc.perform(post("/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("obrigat")));
    }

    private VehicleUpsertCommand toCommand(VehicleRequest request) {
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
}
