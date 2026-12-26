
package com.autocare.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public class PaymentRequest {

    @NotNull(message = "Payment amount is required")
    @DecimalMin(
            value = "0.01",
            message = "Payment amount must be greater than zero"
    )
    @Digits(
            integer = 12,
            fraction = 2,
            message = "Payment amount can have maximum 2 decimal places"
    )
    private BigDecimal amount;

    @NotBlank(message = "Payment method is required")
    @Pattern(
            regexp = "(?i)CASH|UPI|CARD|BANK_TRANSFER",
            message = "Payment method must be CASH, UPI, CARD or BANK_TRANSFER"
    )
    private String paymentMethod;

    public PaymentRequest() {
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
