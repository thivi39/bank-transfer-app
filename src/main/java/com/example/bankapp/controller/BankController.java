package com.example.bankapp.controller;

import com.example.bankapp.dto.TransferRequest;
import com.example.bankapp.exception.AccountNotFoundException;
import com.example.bankapp.exception.BankException;
import com.example.bankapp.model.Customer;
import com.example.bankapp.model.TransactionStatus;
import com.example.bankapp.service.BankService;
import com.example.bankapp.service.TransactionAuditService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequiredArgsConstructor
@Slf4j
public class BankController {
    private final BankService bank;
    private final TransactionAuditService audit;

    @Value("${bank.transfer.fee-enabled:true}")
    private boolean feeEnabled;

    @GetMapping("/")
    public String dashboard(@RequestParam(required = false) String keyword, Model model) {
        return loadDashboard(model, keyword);
    }

    @PostMapping("/customers")
    public String createCustomer(@Valid @ModelAttribute("customer") Customer customer, BindingResult errors,
                                 Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            return loadDashboard(model, null);
        }
        try {
            bank.createCustomer(customer);
            flash.addFlashAttribute("success", "Customer added");
        } catch (BankException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "The account number or email address already exists");
        }
        return "redirect:/";
    }

    @PostMapping(value = "/transfer", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public String transfer(@Valid @ModelAttribute("transferRequest") TransferRequest request, BindingResult errors,
                           Model model, RedirectAttributes flash) {
        return submitTransfer(request, errors, model, flash);
    }

    @PostMapping(value = "/transfer", consumes = MediaType.APPLICATION_JSON_VALUE)
    public String transferJson(@Valid @RequestBody TransferRequest request, BindingResult errors,
                               Model model, RedirectAttributes flash) {
        model.addAttribute("transferRequest", request);
        model.addAttribute(BindingResult.MODEL_KEY_PREFIX + "transferRequest", errors);
        return submitTransfer(request, errors, model, flash);
    }

    @GetMapping("/accounts/{accountNumber}/history")
    public String history(@PathVariable String accountNumber, Model model) {
        try {
            model.addAttribute("customer", bank.requireAccount(accountNumber));
        } catch (AccountNotFoundException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage(), ex);
        }
        model.addAttribute("transactions", bank.history(accountNumber));
        model.addAttribute("totalSent", bank.totalSent(accountNumber));
        return "history";
    }

    @GetMapping("/large-transfers")
    public String largeTransfers(@RequestParam(defaultValue = "10000") BigDecimal min, Model model) {
        if (min.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum amount cannot be negative");
        }
        model.addAttribute("min", min);
        model.addAttribute("transactions", bank.largeTransfers(min));
        return "large-transfers";
    }

    @GetMapping("/deposit")
    public String depositForm(Model model) {
        model.addAttribute("customers", customerAccounts());
        return "deposit";
    }

    @GetMapping("/withdraw")
    public String withdrawalForm(Model model) {
        model.addAttribute("customers", customerAccounts());
        return "withdraw";
    }

    @PostMapping("/deposit")
    public String deposit(@RequestParam String accountNumber, @RequestParam String amount, RedirectAttributes flash) {
        try {
            bank.deposit(accountNumber, new BigDecimal(amount));
            flash.addFlashAttribute("success", "Deposit completed");
        } catch (NumberFormatException ex) {
            flash.addFlashAttribute("error", "Enter a valid amount");
        } catch (BankException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            flash.addFlashAttribute("error", "The deposit would exceed the maximum balance");
        }
        return "redirect:/deposit";
    }

    @PostMapping("/withdraw")
    public String withdraw(@RequestParam String accountNumber, @RequestParam String amount, RedirectAttributes flash) {
        try {
            bank.withdraw(accountNumber, new BigDecimal(amount));
            flash.addFlashAttribute("success", "Withdrawal completed");
        } catch (NumberFormatException ex) {
            flash.addFlashAttribute("error", "Enter a valid amount");
        } catch (BankException ex) {
            flash.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/withdraw";
    }

    private String submitTransfer(TransferRequest request, BindingResult errors, Model model, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            return loadDashboard(model, null);
        }
        try {
            bank.transfer(request.getFromAccount(), request.getToAccount(), request.getAmount(), request.isSimulateFailure());
            flash.addFlashAttribute("success", "Transfer completed");
        } catch (RuntimeException ex) {
            String reason = "Transfer failed. All changes were rolled back.";
            if (ex instanceof BankException) {
                reason = ex.getMessage();
            } else {
                log.error("Transfer failed", ex);
            }
            audit.recordFailure(request.getFromAccount(), request.getToAccount(), request.getAmount(), reason);
            flash.addFlashAttribute("error", reason);
        }
        return "redirect:/";
    }

    private String loadDashboard(Model model, String keyword) {
        if (!model.containsAttribute("transferRequest")) {
            model.addAttribute("transferRequest", new TransferRequest());
        }
        if (!model.containsAttribute("customer")) {
            model.addAttribute("customer", new Customer());
        }
        model.addAttribute("keyword", keyword);
        model.addAttribute("allCustomers", customerAccounts());
        model.addAttribute("customers", bank.listCustomers(keyword));
        model.addAttribute("totalCustomers", bank.customerCount());
        model.addAttribute("totalBalance", bank.totalBalance());
        model.addAttribute("transactions", bank.latestTransactions());
        model.addAttribute("successCount", bank.transactionCount(TransactionStatus.SUCCESS));
        model.addAttribute("failedCount", bank.transactionCount(TransactionStatus.FAILED));
        model.addAttribute("feeEnabled", feeEnabled);
        return "bank";
    }

    private List<Customer> customerAccounts() {
        return bank.listCustomers(null).stream()
                .filter(customer -> !BankService.FEE_ACCOUNT.equals(customer.getAccountNumber()))
                .toList();
    }
}
