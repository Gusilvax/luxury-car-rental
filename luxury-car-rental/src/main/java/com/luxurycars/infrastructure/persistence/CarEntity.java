package com.luxurycars.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cars")
@Getter
@Setter
@NoArgsConstructor
public class CarEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 60)
    private String brand;
    @Column(nullable = false, length = 100)
    private String model;
    @Column(name = "model_year", nullable = false)
    private int year;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal dailyRate;
    @Column(length = 1024)
    private String imageUrl;
    @Column(nullable = false)
    private boolean available;
}
