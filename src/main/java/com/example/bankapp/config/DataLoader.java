package com.example.bankapp.config;

import com.example.bankapp.model.Customer;
import com.example.bankapp.repository.CustomerRepository;
import com.example.bankapp.service.BankService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {
    private final CustomerRepository customers;

    @Value("${bank.transfer.fee-enabled:true}")
    private boolean feeEnabled;

    @Override
    @Transactional
    public void run(String... args) {
        if (customers.countCustomersNative() == 0) {
            customers.saveAll(List.of(
                    new Customer("Kamal Silva", "kamal@example.com", "100001", new BigDecimal("50000.00")),
                    new Customer("Nimali Perera", "nimali@example.com", "100002", new BigDecimal("25000.00")),
                    new Customer("Saman Fernando", "saman@example.com", "100003", new BigDecimal("10000.00"))
            ));
        }
        if (feeEnabled && customers.countAccounts(BankService.FEE_ACCOUNT) == 0) {
            customers.save(new Customer("Bank Fee Account", "bank-fees@example.com", BankService.FEE_ACCOUNT, BigDecimal.ZERO));
        }
    }
}
