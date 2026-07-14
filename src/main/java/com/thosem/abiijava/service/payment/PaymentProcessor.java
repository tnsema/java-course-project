package com.thosem.abiijava.service.payment;

import com.thosem.abiijava.entity.payment.Payment;
import com.thosem.abiijava.enums.payment.PaymentProvider;

public interface PaymentProcessor {
    PaymentProvider provider();
    PaymentStartResult start(Payment payment, String returnUrl, String cancelUrl);
}
