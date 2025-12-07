package com.example.veiculos.domain.model.valueobjects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Value object para representar preco com moeda (default USD).
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Preco {

    @Column(name = "preco_usd", nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    @Column(name = "preco_moeda", nullable = false, length = 3)
    private String moeda;

    private Preco(BigDecimal valor, String moeda) {
        if (valor == null || valor.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Valor de preco invalido");
        }
        if (moeda == null || moeda.isBlank()) {
            throw new IllegalArgumentException("Moeda invalida");
        }
        this.valor = valor;
        this.moeda = moeda.toUpperCase();
    }

    public static Preco usd(BigDecimal valor) {
        return new Preco(valor, "USD");
    }

    public Preco withValor(BigDecimal novoValor) {
        return new Preco(novoValor, this.moeda);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Preco preco = (Preco) o;
        return valor.compareTo(preco.valor) == 0 && moeda.equals(preco.moeda);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor, moeda);
    }

    @Override
    public String toString() {
        return valor + " " + moeda;
    }
}
