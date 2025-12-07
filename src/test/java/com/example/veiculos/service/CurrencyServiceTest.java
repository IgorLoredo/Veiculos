package com.example.veiculos.service;

import com.example.veiculos.infrastructure.adapters.output.external.CurrencyService;
import com.example.veiculos.core.domain.exception.ExternalServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CurrencyServiceTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOps;

    @InjectMocks
    private CurrencyService currencyService;

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(currencyService, "ttlMinutes", 30L);
        given(redisTemplate.opsForValue()).willReturn(valueOps);
    }

    @Test
    void shouldReturnCachedValueFromRedis() {
        given(valueOps.get("usd-brl-rate")).willReturn("5.10");

        BigDecimal rate = currencyService.getUsdBrlRate();

        assertThat(rate).isEqualByComparingTo("5.10");
        verify(restTemplate, never()).getForObject(any(String.class), eq(Map.class));
    }

    @Test
    void shouldFetchFromAwesomeApiWhenNoCache() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        Map<String, Object> awesome = new HashMap<>();
        Map<String, String> usd = new HashMap<>();
        usd.put("bid", "4.90");
        awesome.put("USDBRL", usd);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(awesome);

        BigDecimal rate = currencyService.getUsdBrlRate();

        assertThat(rate).isEqualByComparingTo("4.90");
        verify(valueOps).set(eq("usd-brl-rate"), eq("4.90"), any());
    }

    @Test
    void shouldFallbackToFrankfurter() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(null);

        Map<String, Object> frankfurter = new HashMap<>();
        Map<String, String> rates = new HashMap<>();
        rates.put("BRL", "4.80");
        frankfurter.put("rates", rates);
        given(restTemplate.getForObject("https://api.frankfurter.app/latest?from=USD&to=BRL", Map.class))
                .willReturn(frankfurter);

        BigDecimal rate = currencyService.getUsdBrlRate();
        assertThat(rate).isEqualByComparingTo("4.80");
    }

    @Test
    void shouldThrowWhenApisFail() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(null);
        given(restTemplate.getForObject("https://api.frankfurter.app/latest?from=USD&to=BRL", Map.class))
                .willReturn(null);

        assertThatThrownBy(() -> currencyService.getUsdBrlRate())
                .isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void convertBrlToUsdShouldUseCachedRate() {
        given(valueOps.get("usd-brl-rate")).willReturn("5.00");

        BigDecimal usd = currencyService.convertBrlToUsd(new BigDecimal("50.00"));

        assertThat(usd).isEqualByComparingTo("10.00");
    }

    @Test
    void convertUsdToBrlShouldUseRate() {
        given(valueOps.get("usd-brl-rate")).willReturn("4.00");

        BigDecimal brl = currencyService.convertUsdToBrl(new BigDecimal("25.00"));

        assertThat(brl).isEqualByComparingTo("100.00");
    }

    @Test
    void shouldUseLocalCacheWhenRedisIsEmpty() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        @SuppressWarnings("unchecked")
        AtomicReference<BigDecimal> localRate = (AtomicReference<BigDecimal>) ReflectionTestUtils.getField(currencyService, "localCacheRate");
        @SuppressWarnings("unchecked")
        AtomicReference<Instant> localExpiry = (AtomicReference<Instant>) ReflectionTestUtils.getField(currencyService, "localCacheExpiry");
        localRate.set(new BigDecimal("4.75"));
        localExpiry.set(Instant.now().plusSeconds(60));

        BigDecimal rate = currencyService.getUsdBrlRate();

        assertThat(rate).isEqualByComparingTo("4.75");
        verify(restTemplate, never()).getForObject(any(String.class), eq(Map.class));
    }

    @Test
    void shouldPersistRateInLocalCacheIfRedisWriteFails() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);

        Map<String, Object> awesome = new HashMap<>();
        Map<String, String> usd = new HashMap<>();
        usd.put("bid", "5.20");
        awesome.put("USDBRL", usd);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(awesome);
        willThrow(new DataAccessResourceFailureException("redis down"))
                .given(valueOps).set(eq("usd-brl-rate"), eq("5.20"), any());

        BigDecimal firstFetch = currencyService.getUsdBrlRate();
        assertThat(firstFetch).isEqualByComparingTo("5.20");

        BigDecimal cached = currencyService.getUsdBrlRate();
        assertThat(cached).isEqualByComparingTo("5.20");
        verify(restTemplate).getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class);
    }

    @Test
    void shouldThrowWhenRateInvalidOnConvertBrlToUsd() {
        given(valueOps.get("usd-brl-rate")).willReturn("0");

        assertThatThrownBy(() -> currencyService.convertBrlToUsd(new BigDecimal("10.00")))
                .isInstanceOf(ExternalServiceException.class);
    }

    @Test
    void shouldIgnoreRedisReadFailures() {
        willThrow(new DataAccessResourceFailureException("redis down"))
                .given(valueOps).get("usd-brl-rate");

        Map<String, Object> awesome = new HashMap<>();
        Map<String, String> usd = new HashMap<>();
        usd.put("bid", "4.10");
        awesome.put("USDBRL", usd);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(awesome);

        BigDecimal rate = currencyService.getUsdBrlRate();
        assertThat(rate).isEqualByComparingTo("4.10");
    }

    @Test
    void shouldIgnoreExpiredLocalCache() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        @SuppressWarnings("unchecked")
        AtomicReference<BigDecimal> localRate = (AtomicReference<BigDecimal>) ReflectionTestUtils.getField(currencyService, "localCacheRate");
        @SuppressWarnings("unchecked")
        AtomicReference<Instant> localExpiry = (AtomicReference<Instant>) ReflectionTestUtils.getField(currencyService, "localCacheExpiry");
        localRate.set(new BigDecimal("4.50"));
        localExpiry.set(Instant.now().minusSeconds(5));

        Map<String, Object> awesome = new HashMap<>();
        Map<String, String> usd = new HashMap<>();
        usd.put("bid", "5.30");
        awesome.put("USDBRL", usd);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(awesome);

        BigDecimal rate = currencyService.getUsdBrlRate();
        assertThat(rate).isEqualByComparingTo("5.30");
    }

    @Test
    void shouldFallbackWhenAwesomeReturnsBidNull() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        Map<String, Object> awesome = new HashMap<>();
        awesome.put("USDBRL", new HashMap<String, String>()); // bid null
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(awesome);

        Map<String, Object> frankfurter = new HashMap<>();
        Map<String, String> rates = new HashMap<>();
        rates.put("BRL", "4.70");
        frankfurter.put("rates", rates);
        given(restTemplate.getForObject("https://api.frankfurter.app/latest?from=USD&to=BRL", Map.class))
                .willReturn(frankfurter);

        BigDecimal rate = currencyService.getUsdBrlRate();
        assertThat(rate).isEqualByComparingTo("4.70");
    }

    @Test
    void shouldFallbackWhenAwesomeThrows() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        willThrow(new RestClientException("fail"))
                .given(restTemplate).getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class);

        Map<String, Object> frankfurter = new HashMap<>();
        Map<String, String> rates = new HashMap<>();
        rates.put("BRL", "4.60");
        frankfurter.put("rates", rates);
        given(restTemplate.getForObject("https://api.frankfurter.app/latest?from=USD&to=BRL", Map.class))
                .willReturn(frankfurter);

        BigDecimal rate = currencyService.getUsdBrlRate();
        assertThat(rate).isEqualByComparingTo("4.60");
    }

    @Test
    void shouldThrowWhenFrankfurterThrowsAfterAwesomeFailure() {
        given(valueOps.get("usd-brl-rate")).willReturn(null);
        given(restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class))
                .willReturn(null);
        willThrow(new RestClientException("frankfurter down"))
                .given(restTemplate).getForObject("https://api.frankfurter.app/latest?from=USD&to=BRL", Map.class);

        assertThatThrownBy(() -> currencyService.getUsdBrlRate())
                .isInstanceOf(ExternalServiceException.class);
    }
}
