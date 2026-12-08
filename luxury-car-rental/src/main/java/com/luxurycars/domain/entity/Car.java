package com.luxurycars.domain.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.Getter;

/** Entidade de dominio: sem Spring, JPA ou dependencias de infraestrutura. */
@Getter
public class Car {
    private final Long id;
    private final String brand;
    private final String model;
    private final int year;
    private final BigDecimal dailyRate;
    private final String imageUrl;
    private boolean available;

    public Car(Long id, String brand, String model, int year, BigDecimal dailyRate,
               String imageUrl, boolean available) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("ID do carro inválido.");
        }
        if (brand == null || brand.isBlank() || model == null || model.isBlank()) {
            throw new IllegalArgumentException("Marca e modelo são obrigatórios.");
        }
        if (year < 1886 || year > 2100 || dailyRate == null || dailyRate.signum() <= 0) {
            throw new IllegalArgumentException("Ano ou diária inválidos.");
        }
        this.id = id;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.dailyRate = dailyRate.setScale(2, RoundingMode.UNNECESSARY);
        this.imageUrl = imageUrl;
        this.available = available;
    }

    public void rent() {
        if (!available) {
            throw new IllegalStateException("Este carro já foi alugado.");
        }
        available = false;
    }
}
