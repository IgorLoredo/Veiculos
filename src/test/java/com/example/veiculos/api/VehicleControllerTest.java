package com.example.veiculos.api;

import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.repository.VehicleRepository;
import com.example.veiculos.service.CurrencyService;
import com.example.veiculos.service.VehicleService;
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
    private VehicleService vehicleService;

    @MockBean
    private CurrencyService currencyService;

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
        vehicleService.createVehicle(request);

        mockMvc.perform(post("/veiculos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Placa")));
    }
}
