package com.luxurycars.adapters.gateway;

import com.luxurycars.domain.entity.Car;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** Porta interna; o pacote segue a estrutura solicitada, sem frameworks. */
public interface CarRepositoryGateway {
    List<Car> findAvailable();
    Optional<Car> findById(Long id);
    Optional<Car> findByIdForUpdate(Long id);
    Car save(Car car);
    void seedInitialData(List<Car> cars);

    /** Unidade de trabalho compartilhada entre carros e pagamentos. */
    <T> T inTransaction(Supplier<T> work);
}
