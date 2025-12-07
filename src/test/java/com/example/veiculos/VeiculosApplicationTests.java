package com.example.veiculos;

import com.example.veiculos.infrastructure.adapters.output.external.CurrencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.math.BigDecimal;
import java.math.RoundingMode;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@SpringBootTest
class VeiculosApplicationTests {

	@MockBean
	private CurrencyService currencyService;

	@BeforeEach
	void setupMocks() {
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
	void contextLoads() {
	}

}
