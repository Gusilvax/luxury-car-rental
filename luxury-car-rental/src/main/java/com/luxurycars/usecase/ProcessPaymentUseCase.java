package com.luxurycars.usecase;

import com.luxurycars.adapters.gateway.CarRepositoryGateway;
import com.luxurycars.adapters.gateway.PaymentGateway;
import com.luxurycars.domain.entity.Car;
import com.luxurycars.domain.entity.Payment;
import com.luxurycars.domain.entity.PaymentMethod;
import com.luxurycars.domain.entity.PaymentStatus;
import java.math.BigDecimal;
import java.util.NoSuchElementException;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProcessPaymentUseCase {
    private final CarRepositoryGateway carRepository;
    private final PaymentGateway paymentGateway;
    private final RentCarUseCase rentCar;

    public Payment processCard(Long carId, int days, PaymentMethod method, String demoCardToken) {
        if (method != PaymentMethod.CREDIT_CARD && method != PaymentMethod.DEBIT_CARD) {
            throw new IllegalArgumentException("Escolha crédito ou débito.");
        }
        validateDays(days);
        return carRepository.inTransaction(() -> {
            Car car = availableCarForUpdate(carId);
            Payment payment = paymentGateway.processCard(carId, total(car, days), method, demoCardToken);
            if (payment.getStatus() == PaymentStatus.APPROVED) {
                rentCar.execute(carId);
            }
            return payment;
        });
    }

    public Payment generatePix(Long carId, int days) {
        validateDays(days);
        return carRepository.inTransaction(() -> {
            Car car = availableCarForUpdate(carId);
            return paymentGateway.generatePix(carId, total(car, days));
        });
    }

    /** Confirma somente a simulacao; em producao, a origem seria um webhook verificado. */
    public Payment confirmPix(Long paymentId) {
        return carRepository.inTransaction(() -> {
            Payment snapshot = findById(paymentId);
            if (snapshot.getMethod() != PaymentMethod.PIX) {
                throw new IllegalArgumentException("Este pagamento não é Pix.");
            }
            // Ordem de bloqueio consistente: carro, depois pagamento.
            Car car = carRepository.findByIdForUpdate(snapshot.getCarId())
                    .orElseThrow(() -> new NoSuchElementException("Carro não encontrado."));
            Payment payment = paymentGateway.findByIdForUpdate(paymentId)
                    .orElseThrow(() -> new NoSuchElementException("Pagamento não encontrado."));
            if (payment.getStatus() != PaymentStatus.PENDING) {
                return payment;
            }
            if (car.isAvailable()) {
                rentCar.execute(car.getId());
                payment.approve();
            } else {
                payment.fail();
            }
            return paymentGateway.save(payment);
        });
    }

    public Payment findById(Long id) {
        return paymentGateway.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Pagamento não encontrado."));
    }

    private Car availableCarForUpdate(Long id) {
        Car car = carRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NoSuchElementException("Carro não encontrado."));
        if (!car.isAvailable()) {
            throw new IllegalStateException("Este carro acabou de ser alugado. Escolha outro da coleção.");
        }
        return car;
    }

    private void validateDays(int days) {
        if (days < 1 || days > 30) {
            throw new IllegalArgumentException("O período deve ser de 1 a 30 diárias.");
        }
    }

    private BigDecimal total(Car car, int days) {
        return car.getDailyRate().multiply(BigDecimal.valueOf(days));
    }
}
