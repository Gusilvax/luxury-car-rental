package com.luxurycars.usecase;

import com.luxurycars.adapters.gateway.CarRepositoryGateway;
import com.luxurycars.domain.entity.Car;
import java.util.List;
import java.util.NoSuchElementException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ListAvailableCarsUseCase {
    private final CarRepositoryGateway carRepository;

    public List<Car> execute() {
        return carRepository.findAvailable();
    }

    public Car findById(Long id) {
        return carRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Carro não encontrado."));
    }
}
