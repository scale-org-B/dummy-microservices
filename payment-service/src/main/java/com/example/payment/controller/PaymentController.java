package com.example.payment.controller;

import com.example.payment.model.Payment;
import com.example.payment.repository.PaymentRepository;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentRepository paymentRepository;

    public PaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping
    public List<Payment> getAllPayments() {
        return paymentRepository.findAll();
    }

    @PostMapping
    public Payment processPayment(@RequestBody PaymentRequest request) {
        String status = "SUCCESS";
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            status = "FAILED";
        }

        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Payment payment = new Payment(
                request.getOrderId(),
                request.getAmount(),
                status,
                transactionId
        );

        return paymentRepository.save(payment);
    }

    public static class PaymentRequest {
        private Long orderId;
        private BigDecimal amount;

        public PaymentRequest() {}

        public PaymentRequest(Long orderId, BigDecimal amount) {
            this.orderId = orderId;
            this.amount = amount;
        }

        public Long getOrderId() {
            return orderId;
        }

        public void setOrderId(Long orderId) {
            this.orderId = orderId;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }
}
