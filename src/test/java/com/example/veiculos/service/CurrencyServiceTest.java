package com.example.veiculos.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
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
}
