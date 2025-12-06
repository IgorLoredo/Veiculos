package com.example.veiculos.api;

import com.example.veiculos.api.dto.VehicleRequest;
import com.example.veiculos.api.dto.VehicleResponse;
import com.example.veiculos.repository.VehicleRepository;
import com.example.veiculos.service.CurrencyService;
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
}
