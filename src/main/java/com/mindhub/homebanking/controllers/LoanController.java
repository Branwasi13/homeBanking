package com.mindhub.homebanking.controllers;

import com.mindhub.homebanking.dtos.LoanDTO;
import com.mindhub.homebanking.dtos.PageResponse;
import com.mindhub.homebanking.dtos.request.CreateLoanRequest;
import com.mindhub.homebanking.dtos.request.LoanApplicationRequest;
import com.mindhub.homebanking.models.Account;
import com.mindhub.homebanking.models.Client;
import com.mindhub.homebanking.models.ClientLoan;
import com.mindhub.homebanking.models.Loan;
import com.mindhub.homebanking.models.Transaction;
import com.mindhub.homebanking.services.AccountService;
import com.mindhub.homebanking.services.ClientLoanService;
import com.mindhub.homebanking.services.ClientService;
import com.mindhub.homebanking.services.LoanService;
import com.mindhub.homebanking.services.TransactionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static com.mindhub.homebanking.models.ClientLoan.interestLoan;
import static com.mindhub.homebanking.models.TransactionType.CREDIT;
import static java.util.stream.Collectors.toList;

@RestController
public class LoanController {
    private final ClientService clientService;
    private final AccountService accountService;
    private final ClientLoanService clientLoanService;
    private final TransactionService transactionService;
    private final LoanService loanService;

    public LoanController(
            ClientService clientService,
            AccountService accountService,
            ClientLoanService clientLoanService,
            TransactionService transactionService,
            LoanService loanService
    ) {
        this.clientService = clientService;
        this.accountService = accountService;
        this.clientLoanService = clientLoanService;
        this.transactionService = transactionService;
        this.loanService = loanService;
    }

    @Transactional
    @PostMapping("/api/loans")
    public ResponseEntity<Object> addLoan(@Validated @RequestBody LoanApplicationRequest request, Authentication authentication) {
        Client currentClient = getAuthenticatedClient(authentication);
        Account destinationAccount = accountService.findByNumber(request.getDestinyAccount());
        Loan loan = loanService.findLoanById(request.getId());

        if (destinationAccount == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Account doesn't exist");
        }
        if (loan == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The type of loan does not exist");
        }
        if (request.getAmount() > loan.getMaxAmount()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Amount limit exceeded");
        }
        if (!loan.getPayments().contains(request.getPayments())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Payments not allowed");
        }
        if (!currentClient.getAccounts().contains(destinationAccount)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Destination account doesn't belong to the authenticated client");
        }

        boolean hasSameLoan = currentClient.getClientLoans().stream()
                .anyMatch(clientLoan -> clientLoan.getLoan().equals(loan));
        if (hasSameLoan) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You already have an active " + loan.getName());
        }

        double updatedBalance = destinationAccount.getBalance() + request.getAmount();
        Transaction creditTransaction = new Transaction(
                CREDIT,
                request.getAmount(),
                loan.getName() + " loan approved",
                LocalDateTime.now(),
                destinationAccount,
                updatedBalance
        );

        transactionService.saveTransaction(creditTransaction);
        destinationAccount.setBalance(updatedBalance);
        accountService.saveAccount(destinationAccount);

        ClientLoan clientLoan = new ClientLoan(request.getAmount(), request.getPayments(), currentClient, loan);
        interestLoan(loan, clientLoan);
        clientLoanService.saveClientLoan(clientLoan);

        return ResponseEntity.status(HttpStatus.CREATED).body("Loan approved");
    }

    @GetMapping("/api/loans")
    public List<LoanDTO> getLoans() {
        return loanService.getAllLoans().stream().map(LoanDTO::new).collect(toList());
    }

    @GetMapping("/api/loans/paged")
    public PageResponse<LoanDTO> getLoansPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Loan> loansPage = loanService.getAllLoans(pageable);
        Page<LoanDTO> dtoPage = loansPage.map(LoanDTO::new);
        return new PageResponse<>(dtoPage);
    }

    @PostMapping("/api/admin/loans")
    public ResponseEntity<String> addAdminLoan(@Validated @RequestBody CreateLoanRequest request, Authentication authentication) {
        Client currentClient = getAuthenticatedClient(authentication);

        if (currentClient == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Missing admin authentication");
        }
        if (!currentClient.getEmail().contains("@admin.com")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You do not have the admin role");
        }

        boolean loanNameAlreadyExists = loanService.getAllLoans().stream()
                .map(Loan::getName)
                .collect(Collectors.toSet())
                .contains(request.getName());
        if (loanNameAlreadyExists) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("A loan with that name already exists");
        }

        loanService.saveLoan(new Loan(request.getName(), request.getMaxAmount(), request.getPayments()));
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    private Client getAuthenticatedClient(Authentication authentication) {
        return clientService.getClientByEmail(authentication.getName());
    }
}
