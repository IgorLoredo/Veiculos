package com.example.veiculos.api.handler;

import com.example.veiculos.infrastructure.adapters.input.web.rest.dto.ApiError;
import com.example.veiculos.core.domain.exception.BusinessException;
import com.example.veiculos.core.domain.exception.ExternalServiceException;
import com.example.veiculos.core.domain.exception.NotFoundException;
import com.example.veiculos.infrastructure.adapters.input.web.rest.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    private HttpServletRequest request(String uri) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRequestURI(uri);
        return req;
    }

    @Test
    void shouldHandleNotFound() {
        ApiError error = handler.handleNotFound(new NotFoundException("nao achei"), request("/veiculos/99"));
        assertThat(error.status()).isEqualTo(404);
        assertThat(error.message()).contains("nao achei");
        assertThat(error.path()).isEqualTo("/veiculos/99");
    }

    @Test
    void shouldHandleBusinessConflict() {
        ApiError error = handler.handleBusiness(new BusinessException("duplicado"), request("/veiculos"));
        assertThat(error.status()).isEqualTo(409);
        assertThat(error.message()).contains("duplicado");
        assertThat(error.error()).isEqualTo("Conflict");
    }

    @Test
    void shouldHandleExternalService() {
        ApiError error = handler.handleExternal(new ExternalServiceException("falhou api"), request("/cotacao"));
        assertThat(error.status()).isEqualTo(502);
        assertThat(error.message()).contains("falhou api");
    }

    @Test
    void shouldHandleGeneric() {
        ApiError error = handler.handleGeneric(new RuntimeException("boom"), request("/any"));
        assertThat(error.status()).isEqualTo(500);
        assertThat(error.message()).isEqualTo("Erro inesperado");
    }

    @Test
    @DisplayName("Deve retornar 503 quando ocorrer erro de acesso a dados")
    void shouldHandleDataAccess() {
        DataAccessResourceFailureException ex = new DataAccessResourceFailureException("db down");
        ApiError error = handler.handleDataAccess(ex, request("/veiculos"));
        assertThat(error.status()).isEqualTo(503);
        assertThat(error.error()).isEqualTo("Service Unavailable");
        assertThat(error.message()).isEqualTo("Servico indisponivel, tente novamente");
    }
}
