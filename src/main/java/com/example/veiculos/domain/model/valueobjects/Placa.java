package com.example.veiculos.domain.model.valueobjects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Value object para placa com normalizacao e validacao do padrao brasileiro (ABC1D23).
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Placa {
    private static final Pattern PADRAO = Pattern.compile("^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$");

    @Column(name = "placa", nullable = false, length = 15)
    private String valor;

    private Placa(String valorNormalizado) {
        this.valor = valorNormalizado;
    }

    public static Placa of(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Placa vazia");
        }
        String normalized = valor.toUpperCase();
        if (!PADRAO.matcher(normalized).matches()) {
            throw new IllegalArgumentException("Placa deve seguir o padrao brasileiro (ABC1D23)");
        }
        return new Placa(normalized);
    }

    public String value() {
        return valor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Placa placa = (Placa) o;
        return valor.equals(placa.valor);
    }

    @Override
    public int hashCode() {
        return Objects.hash(valor);
    }

    @Override
    public String toString() {
        return valor;
    }
}
