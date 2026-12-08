package com.luxurycars.domain.entity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import lombok.Getter;

@Getter
public class Payment {
    private final Long id;
    private final Long carId;
    private final BigDecimal amount;
    private final PaymentMethod method;
    private PaymentStatus status;
    private final String qrCodeBase64;
    private final String pixCopyPaste;

    public Payment(Long id, Long carId, BigDecimal amount, PaymentMethod method,
                   PaymentStatus status, String qrCodeBase64, String pixCopyPaste) {
        if ((id != null && id <= 0) || carId == null || carId <= 0
                || amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Dados de pagamento inválidos.");
        }
        this.id = id;
        this.carId = carId;
        this.amount = amount.setScale(2, RoundingMode.UNNECESSARY);
        this.method = Objects.requireNonNull(method, "Forma de pagamento obrigatória.");
        this.status = Objects.requireNonNull(status, "Status obrigatório.");
        this.qrCodeBase64 = qrCodeBase64;
        this.pixCopyPaste = pixCopyPaste;
    }

    public void approve() {
        if (status == PaymentStatus.FAILED) {
            throw new IllegalStateException("Pagamento recusado não pode ser aprovado.");
        }
        status = PaymentStatus.APPROVED;
    }

    public void fail() {
        if (status == PaymentStatus.APPROVED) {
            throw new IllegalStateException("Pagamento aprovado não pode ser recusado.");
        }
        status = PaymentStatus.FAILED;
    }
}
