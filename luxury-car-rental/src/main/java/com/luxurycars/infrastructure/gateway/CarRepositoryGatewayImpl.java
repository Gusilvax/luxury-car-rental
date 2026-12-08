package com.luxurycars.infrastructure.gateway;

import com.luxurycars.adapters.gateway.CarRepositoryGateway;
import com.luxurycars.domain.entity.Car;
import com.luxurycars.infrastructure.persistence.CarEntity;
import com.luxurycars.infrastructure.persistence.SpringCarRepository;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@RequiredArgsConstructor
public class CarRepositoryGatewayImpl implements CarRepositoryGateway {
    private final SpringCarRepository repository;
    private final PlatformTransactionManager transactionManager;

    @Override
    public List<Car> findAvailable() {
        return repository.findByAvailableTrueOrderByIdAsc().stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<Car> findById(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Car> findByIdForUpdate(Long id) {
        return repository.findByIdForUpdate(id).map(this::toDomain);
    }

    @Override
    public Car save(Car car) {
        return inTransaction(() -> {
            CarEntity entity = car.getId() == null ? new CarEntity()
                    : repository.findById(car.getId()).orElseThrow();
            entity.setBrand(car.getBrand());
            entity.setModel(car.getModel());
            entity.setYear(car.getYear());
            entity.setDailyRate(car.getDailyRate());
            entity.setImageUrl(car.getImageUrl());
            entity.setAvailable(car.isAvailable());
            return toDomain(repository.save(entity));
        });
    }

    @Override
    public void seedInitialData(List<Car> cars) {
        inTransaction(() -> {
            if (repository.count() == 0) {
                cars.forEach(this::save);
            }
            return null;
        });
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return new TransactionTemplate(transactionManager).execute(status -> work.get());
    }

    private Car toDomain(CarEntity entity) {
        return new Car(entity.getId(), entity.getBrand(), entity.getModel(), entity.getYear(),
                entity.getDailyRate(), entity.getImageUrl(), entity.isAvailable());
    }
}
