package com.example.veiculos.application.port.out;

import java.math.BigDecimal;

public interface CurrencyPort {
    BigDecimal getUsdBrlRate();
    BigDecimal convertBrlToUsd(BigDecimal valueBrl);
    BigDecimal convertBrlToUsd(BigDecimal valueBrl, BigDecimal rate);
    BigDecimal convertUsdToBrl(BigDecimal valueUsd);
    BigDecimal convertUsdToBrl(BigDecimal valueUsd, BigDecimal rate);
}
