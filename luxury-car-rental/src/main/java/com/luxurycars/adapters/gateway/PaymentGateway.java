package com.luxurycars.adapters.gateway;

import com.luxurycars.domain.entity.Payment;
import com.luxurycars.domain.entity.PaymentMethod;
import java.math.BigDecimal;
import java.util.Optional;

public interface PaymentGateway {
    Payment processCard(Long carId, BigDecimal amount, PaymentMethod method, String demoCardToken);
    Payment generatePix(Long carId, BigDecimal amount);
    Optional<Payment> findById(Long id);
    Optional<Payment> findByIdForUpdate(Long id);
    Payment save(Payment payment);
}
