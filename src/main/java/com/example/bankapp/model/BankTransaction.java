package com.example.bankapp.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bank_transactions")
@Getter
@NoArgsConstructor
public class BankTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 6)
    private String fromAccount;

    @Column(length = 6)
    private String toAccount;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(precision = 14, scale = 2)
    private BigDecimal fee;

    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TransactionStatus status;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public BankTransaction(String fromAccount, String toAccount, BigDecimal amount, BigDecimal fee,
                           TransactionType type, TransactionStatus status, String description) {
        this.fromAccount = fromAccount;
        this.toAccount = toAccount;
        this.amount = amount;
        this.fee = fee;
        this.type = type;
        this.status = status;
        this.description = description;
        this.createdAt = LocalDateTime.now();
    }
}
