package com.mindhub.homebanking.controllers;

import com.mindhub.homebanking.dtos.LoanDTO;
import com.mindhub.homebanking.dtos.PageResponse;
import com.mindhub.homebanking.dtos.request.CreateLoanRequest;
import com.mindhub.homebanking.dtos.request.LoanApplicationRequest;
import com.mindhub.homebanking.models.*;
import com.mindhub.homebanking.services.*;
import org.springframework.beans.factory.annotation.Autowired;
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
    @Autowired
    private ClientService clientService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private ClientLoanService clientLoanService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private LoanService loanService;

    @Transactional
    @PostMapping("/api/loans")
    public ResponseEntity<Object> addLoan(@Validated @RequestBody LoanApplicationRequest request, Authentication authentication) {

        Client currentClient = clientService.getClientByEmail(authentication.getName());

        Account destinyAccount = accountService.findByNumber(request.getDestinyAccount());

        Loan loanId = loanService.findLoanById(request.getId());

        if(destinyAccount == null){
            return new ResponseEntity<>("account doesn't exist", HttpStatus.FORBIDDEN);
        }

        if (loanId == null) {
            return new ResponseEntity<>("The type of loan does not exist", HttpStatus.FORBIDDEN);
        }

        if(request.getAmount() > loanId.getMaxAmount()){
            return new ResponseEntity<>("Amount limit exceeded", HttpStatus.FORBIDDEN);
        }

        if(!loanId.getPayments().contains(request.getPayments())){
            return new ResponseEntity<>("Payments not allowed", HttpStatus.FORBIDDEN);
        }

        if(!currentClient.getAccounts().contains(destinyAccount)){
            return new ResponseEntity<>("Destiny account doesn't match with client user", HttpStatus.FORBIDDEN);
        }

        if (currentClient.getClientLoans().stream().anyMatch(clientLoan -> clientLoan.getLoan() == loanId)) {
            return new ResponseEntity<>("You already have an active "+ loanId.getName(), HttpStatus.FORBIDDEN);
        }

        Double balanceCredit = destinyAccount.getBalance() + request.getAmount();

        Transaction creditTransaction = new Transaction(CREDIT, request.getAmount(), loanId.getName()+ " loan approved", LocalDateTime.now(), destinyAccount, balanceCredit);

        transactionService.saveTransaction(creditTransaction);

        destinyAccount.setBalance(destinyAccount.getBalance() + request.getAmount());

        ClientLoan clientLoan = new ClientLoan(request.getAmount(), request.getPayments(), currentClient, loanId);

        interestLoan(loanId, clientLoan);

        clientLoanService.saveClientLoan(clientLoan);

        return new ResponseEntity<>("Loan approved", HttpStatus.CREATED);
    }

    @GetMapping("/api/loans")
    public List<LoanDTO> getLoans(){
        return loanService.getAllLoans().stream().map(LoanDTO::new).collect(toList());
    }

    @GetMapping("/api/loans/paged")
    public PageResponse<LoanDTO> getLoansPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size){
        Pageable pageable = PageRequest.of(page, size);
        Page<Loan> loansPage = loanService.getAllLoans(pageable);
        Page<LoanDTO> dtoPage = loansPage.map(LoanDTO::new);
        return new PageResponse<>(dtoPage);
    }

    @PostMapping("/api/admin/loans")
    public ResponseEntity<String> addAdminLoan(@Validated @RequestBody CreateLoanRequest request, Authentication authentication){

        Client adminAuthentication = clientService.getClientByEmail(authentication.getName());
        if(adminAuthentication == null){
            return new ResponseEntity<>("missing admin authentication", HttpStatus.FORBIDDEN);
        }

        if(!adminAuthentication.getEmail().contains("@admin.com")){
            return new ResponseEntity<>("you do not have the admin role", HttpStatus.FORBIDDEN);
        }

        if(loanService.getAllLoans().stream().map(Loan::getName).collect(Collectors.toSet()).contains(request.getName())){
            return new ResponseEntity<>("same name of previous loan", HttpStatus.FORBIDDEN);
        }

        loanService.saveLoan(new Loan(request.getName(), request.getMaxAmount(), request.getPayments()));

        return new ResponseEntity<>(HttpStatus.CREATED);
    }
}
