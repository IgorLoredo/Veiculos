package com.example.veiculos.domain.model.valueobjects;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Value object para representar a cotacao USD/BRL.
 */
public final class CotacaoDolar {

    private final BigDecimal taxa;

    private CotacaoDolar(BigDecimal taxa) {
        if (taxa == null || taxa.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Taxa de cotacao invalida");
        }
        this.taxa = taxa;
    }

    public static CotacaoDolar of(BigDecimal taxa) {
        return new CotacaoDolar(taxa);
    }

    public BigDecimal taxa() {
        return taxa;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CotacaoDolar that = (CotacaoDolar) o;
        return taxa.compareTo(that.taxa) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(taxa);
    }
}
