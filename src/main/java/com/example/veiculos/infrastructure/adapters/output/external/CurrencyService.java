package com.example.veiculos.infrastructure.adapters.output.external;

import com.example.veiculos.core.domain.exception.ExternalServiceException;
import com.example.veiculos.core.ports.out.CurrencyPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
@Slf4j
public class CurrencyService implements CurrencyPort {

    private static final String CACHE_KEY = "usd-brl-rate";

    private final RestTemplate restTemplate;
    private final StringRedisTemplate redisTemplate;

    private final AtomicReference<BigDecimal> localCacheRate = new AtomicReference<>();
    private final AtomicReference<Instant> localCacheExpiry = new AtomicReference<>();

    @Value("${currency.cache.ttl-minutes:30}")
    private long ttlMinutes;

    public BigDecimal getUsdBrlRate() {
        BigDecimal cachedRedis = readFromRedis();
        if (cachedRedis != null) {
            log.info("Using USD/BRL rate from Redis cache");
            return cachedRedis;
        }

        BigDecimal cachedLocal = readLocalCache();
        if (cachedLocal != null) {
            log.info("Using USD/BRL rate from local cache");
            return cachedLocal;
        }

        log.info("Cache miss (Redis/local). Fetching USD/BRL rate from external APIs");
        BigDecimal rate = fetchRateFromApis();
        cacheRate(rate);
        return rate;
    }

    public BigDecimal convertBrlToUsd(BigDecimal valueBrl) {
        BigDecimal rate = getUsdBrlRate();
        return convertBrlToUsd(valueBrl, rate);
    }

    public BigDecimal convertBrlToUsd(BigDecimal valueBrl, BigDecimal rate) {
        if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ExternalServiceException("Cotacao USD/BRL invalida");
        }
        return valueBrl.divide(rate, 2, RoundingMode.HALF_UP);
    }

    public BigDecimal convertUsdToBrl(BigDecimal valueUsd) {
        BigDecimal rate = getUsdBrlRate();
        return convertUsdToBrl(valueUsd, rate);
    }

    public BigDecimal convertUsdToBrl(BigDecimal valueUsd, BigDecimal rate) {
        return valueUsd.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal readFromRedis() {
        try {
            String value = redisTemplate.opsForValue().get(CACHE_KEY);
            if (value != null) {
                return new BigDecimal(value);
            }
        } catch (DataAccessException ex) {
            log.debug("Redis indisponivel, seguindo sem cache: {}", ex.getMessage());
        }
        return null;
    }

    private BigDecimal readLocalCache() {
        Instant expiry = localCacheExpiry.get();
        if (expiry != null && expiry.isAfter(Instant.now())) {
            return localCacheRate.get();
        }
        return null;
    }

    private void cacheRate(BigDecimal rate) {
        try {
            redisTemplate.opsForValue().set(CACHE_KEY, rate.toPlainString(), Duration.ofMinutes(ttlMinutes));
        } catch (DataAccessException ex) {
            log.debug("Falha ao gravar no Redis: {}", ex.getMessage());
        }
        localCacheRate.set(rate);
        localCacheExpiry.set(Instant.now().plus(Duration.ofMinutes(ttlMinutes)));
        log.info("Cached USD/BRL rate ttlMinutes={}", ttlMinutes);
    }

    private BigDecimal fetchRateFromApis() {
        Optional<BigDecimal> primary = fetchFromAwesomeApi();
        if (primary.isPresent()) {
            return primary.get();
        }
        log.info("Primary rate source failed/empty. Falling back to Frankfurter");
        Optional<BigDecimal> fallback = fetchFromFrankfurter();
        return fallback.orElseThrow(() -> {
            log.error("All rate sources failed (AwesomeAPI and Frankfurter)");
            return new ExternalServiceException("Nao foi possivel recuperar a cotacao USD/BRL");
        });
    }

    private Optional<BigDecimal> fetchFromAwesomeApi() {
        try {
            Map<?, ?> body = restTemplate.getForObject("https://economia.awesomeapi.com.br/json/last/USD-BRL", Map.class);
            if (body == null || body.get("USDBRL") == null) {
                return Optional.empty();
            }
            Map<?, ?> usd = (Map<?, ?>) body.get("USDBRL");
            Object bid = usd.get("bid");
            if (bid == null) {
                return Optional.empty();
            }
            log.debug("Fetched rate from AwesomeAPI");
            return Optional.of(new BigDecimal(bid.toString()));
        } catch (RestClientException ex) {
            log.warn("API Awesome falhou: {}", ex.getMessage());
            return Optional.empty();
        }
    }

    private Optional<BigDecimal> fetchFromFrankfurter() {
        try {
            Map<?, ?> body = restTemplate.getForObject("https://api.frankfurter.app/latest?from=USD&to=BRL", Map.class);
            if (body == null || body.get("rates") == null) {
                return Optional.empty();
            }
            Map<?, ?> rates = (Map<?, ?>) body.get("rates");
            Object brl = rates.get("BRL");
            if (brl == null) {
                return Optional.empty();
            }
            log.debug("Fetched rate from Frankfurter");
            return Optional.of(new BigDecimal(brl.toString()));
        } catch (RestClientException ex) {
            log.warn("API Frankfurter falhou: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
