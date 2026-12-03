package com.example.bankapp.service;

import com.example.bankapp.exception.AccountNotFoundException;
import com.example.bankapp.exception.BankException;
import com.example.bankapp.exception.InsufficientBalanceException;
import com.example.bankapp.model.BankTransaction;
import com.example.bankapp.model.Customer;
import com.example.bankapp.model.TransactionStatus;
import com.example.bankapp.model.TransactionType;
import com.example.bankapp.repository.BankTransactionRepository;
import com.example.bankapp.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BankService {
    public static final String FEE_ACCOUNT = "999999";

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999999.99");
    private static final BigDecimal FEE_RATE = new BigDecimal("0.01");

    private final CustomerRepository customers;
    private final BankTransactionRepository transactions;

    @Value("${bank.transfer.fee-enabled:true}")
    private boolean feeEnabled;

    @Transactional(rollbackFor = Exception.class)
    public BankTransaction transfer(String fromAccount, String toAccount, BigDecimal amount, boolean simulateFailure) {
        requirePositiveAmount(amount);
        if (fromAccount.equals(toAccount)) {
            throw new BankException("The sender and receiver must be different accounts");
        }
        requireCustomerAccount(fromAccount);
        requireCustomerAccount(toAccount);

        BigDecimal fee = feeEnabled ? amount.multiply(FEE_RATE).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        debit(fromAccount, amount.add(fee));
        if (simulateFailure) {
            throw new BankException("Simulated system failure after the withdrawal. All changes were rolled back.");
        }
        credit(toAccount, amount);
        if (fee.signum() > 0) {
            credit(FEE_ACCOUNT, fee);
        }

        String description = fee.signum() > 0
                ? "Transfer completed (fee LKR " + fee.toPlainString() + ")"
                : "Transfer completed";
        return saveSuccess(fromAccount, toAccount, amount, fee, TransactionType.TRANSFER, description);
    }

    @Transactional
    public Customer createCustomer(Customer request) {
        String account = request.getAccountNumber();
        if (FEE_ACCOUNT.equals(account) || customers.countAccounts(account) > 0) {
            throw new BankException("Account number " + account + " already exists or is reserved");
        }
        String email = request.getEmail().trim();
        if (customers.countEmails(email) > 0) {
            throw new BankException("That email address already exists");
        }
        Customer customer = new Customer(request.getFullName().trim(), email, account, request.getBalance());
        return customers.saveAndFlush(customer);
    }

    @Transactional
    public BankTransaction deposit(String account, BigDecimal amount) {
        requirePositiveAmount(amount);
        requireCustomerAccount(account);
        credit(account, amount);
        return saveSuccess(null, account, amount, null, TransactionType.DEPOSIT, "Deposit completed");
    }

    @Transactional
    public BankTransaction withdraw(String account, BigDecimal amount) {
        requirePositiveAmount(amount);
        requireCustomerAccount(account);
        debit(account, amount);
        return saveSuccess(account, null, amount, null, TransactionType.WITHDRAWAL, "Withdrawal completed");
    }

    public Customer requireAccount(String account) {
        return customers.getByAccountNumber(account).orElseThrow(() -> new AccountNotFoundException(account));
    }

    public List<Customer> listCustomers(String keyword) {
        return keyword == null || keyword.isBlank() ? customers.findAllOrdered() : customers.searchByName(keyword.trim());
    }

    public List<BankTransaction> latestTransactions() {
        return transactions.findAllLatest();
    }

    public List<BankTransaction> history(String account) {
        return transactions.findHistory(account);
    }

    public List<BankTransaction> largeTransfers(BigDecimal minimum) {
        return transactions.findAboveAmount(minimum);
    }

    public BigDecimal totalSent(String account) {
        BigDecimal total = transactions.getTotalSent(account);
        return total == null ? BigDecimal.ZERO : total;
    }

    public long customerCount() {
        return customers.countCustomersNative();
    }

    public BigDecimal totalBalance() {
        BigDecimal total = customers.getTotalBalance();
        return total == null ? BigDecimal.ZERO : total;
    }

    public long transactionCount(TransactionStatus status) {
        return transactions.countByStatus(status);
    }

    private void requireCustomerAccount(String account) {
        if (FEE_ACCOUNT.equals(account)) {
            throw new BankException("The bank fee account is reserved");
        }
        requireAccount(account);
    }

    private void requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new BankException("Enter a positive amount with up to 12 digits and two decimal places");
        }
    }

    private void debit(String account, BigDecimal amount) {
        if (customers.debit(account, amount) == 0) {
            throw new InsufficientBalanceException(account);
        }
    }

    private void credit(String account, BigDecimal amount) {
        if (customers.credit(account, amount) != 1) {
            throw new AccountNotFoundException(account);
        }
    }

    private BankTransaction saveSuccess(String from, String to, BigDecimal amount, BigDecimal fee,
                                        TransactionType type, String description) {
        return transactions.save(new BankTransaction(from, to, amount, fee, type, TransactionStatus.SUCCESS, description));
    }
}
