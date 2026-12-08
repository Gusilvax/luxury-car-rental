package com.luxurycars.usecase;

import com.luxurycars.adapters.gateway.CarRepositoryGateway;
import com.luxurycars.domain.entity.Car;
import java.util.NoSuchElementException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RentCarUseCase {
    private final CarRepositoryGateway carRepository;

    public Car execute(Long carId) {
        return carRepository.inTransaction(() -> {
            Car car = carRepository.findByIdForUpdate(carId)
                    .orElseThrow(() -> new NoSuchElementException("Carro não encontrado."));
            car.rent();
            return carRepository.save(car);
        });
    }
}
