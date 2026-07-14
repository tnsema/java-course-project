package com.thosem.abiijava.service.payment;

import com.thosem.abiijava.entity.payment.Payment;
import com.thosem.abiijava.enums.payment.PaymentProvider;
import org.springframework.stereotype.Service;

@Service
public class ManualPaymentProcessor implements PaymentProcessor {
    @Override
    public PaymentProvider provider() { return PaymentProvider.MANUAL; }

    @Override
    public PaymentStartResult start(Payment payment, String returnUrl, String cancelUrl) {
        return new PaymentStartResult(null, null);
    }
}
