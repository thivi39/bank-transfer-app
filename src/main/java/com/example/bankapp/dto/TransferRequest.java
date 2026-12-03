package com.example.bankapp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class TransferRequest {
    @NotBlank(message = "Select a sender")
    @Pattern(regexp = "[0-9]{6}", message = "Enter a six-digit account number")
    private String fromAccount;

    @NotBlank(message = "Select a receiver")
    @Pattern(regexp = "[0-9]{6}", message = "Enter a six-digit account number")
    private String toAccount;

    @NotNull(message = "Enter an amount")
    @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
    @Digits(integer = 12, fraction = 2, message = "Enter up to 12 digits and two decimal places")
    private BigDecimal amount;

    private boolean simulateFailure;
}
