package com.example.veiculos.api;

import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleRequest;
import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.VehicleResponse;
import com.example.veiculos.infrastructure.adapters.output.persistence.jpa.VehicleRepository;
import com.example.veiculos.core.ports.out.CurrencyPort;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureTestDatabase
class VehicleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VehicleRepository vehicleRepository;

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
    void shouldAuthenticateAndRunCrudFlow() throws Exception {
        String token = obtainToken("admin", "admin123");
        VehicleRequest request = new VehicleRequest("HRV", "Honda", 2024, "Branco", "SUV médio", "PRQ8R90", new BigDecimal("200000"));

        MvcResult createResult = mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();

        VehicleResponse created = objectMapper.readValue(createResult.getResponse().getContentAsString(), VehicleResponse.class);

        mockMvc.perform(get("/veiculos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(created.id()));

        mockMvc.perform(get("/veiculos?marca=Honda")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].marca").value("Honda"));

        mockMvc.perform(get("/veiculos/" + created.id())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.id()));

        var reportResult = mockMvc.perform(get("/veiculos/relatorios/por-marca")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        var reportList = objectMapper.readValue(reportResult.getResponse().getContentAsString(), new TypeReference<java.util.List<java.util.Map<String, Object>>>() {});
        assertThat(reportList).isNotEmpty();
    }

    @Test
    void userRoleCannotCreateVehicles() throws Exception {
        String userToken = obtainToken("user", "user123");
        VehicleRequest request = new VehicleRequest("Kwid", "Renault", 2023, "Branco", "Hatch", "QRS1T23", new BigDecimal("70000"));

        mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void softDeleteShouldHideFromListAndDetail() throws Exception {
        String token = obtainToken("admin", "admin123");
        VehicleResponse created = createVehicle(token, new VehicleRequest("HB20", "Hyundai", 2024, "Azul", "Hatch", "TUV2W34", new BigDecimal("110000")));

        mockMvc.perform(delete("/veiculos/" + created.id())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/veiculos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());

        mockMvc.perform(get("/veiculos/" + created.id())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void patchShouldUpdateSelectedFields() throws Exception {
        String token = obtainToken("admin", "admin123");
        VehicleResponse created = createVehicle(token, new VehicleRequest("Tracker", "Chevrolet", 2024, "Branco", "SUV", "WXY3Z45", new BigDecimal("150000")));

        String patchPayload = """
                {
                  "cor": "Preto",
                  "precoBrl": 140000
                }
                """;

        mockMvc.perform(patch("/veiculos/" + created.id())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cor").value("Preto"))
                .andExpect(jsonPath("$.precoBrl").value(140000));
    }

    private String obtainToken(String user, String password) throws Exception {
        String payload = """
                {"username":"%s","password":"%s"}
                """.formatted(user, password);
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("token").asText();
    }

    private VehicleResponse createVehicle(String token, VehicleRequest request) throws Exception {
        MvcResult createResult = mockMvc.perform(post("/veiculos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readValue(createResult.getResponse().getContentAsString(), VehicleResponse.class);
    }
}
