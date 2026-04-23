package com.mindhub.homebanking.controllers;

import com.mindhub.homebanking.dtos.AccountDTO;
import com.mindhub.homebanking.models.Account;
import com.mindhub.homebanking.models.AccountType;
import com.mindhub.homebanking.models.Client;
import com.mindhub.homebanking.services.AccountService;
import com.mindhub.homebanking.services.ClientService;
import com.mindhub.homebanking.utils.CardUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static java.util.stream.Collectors.toList;

@RestController
@RequestMapping("/api")
public class AccountsController {
    private static final long MAX_ACTIVE_ACCOUNTS = 3;

    private final AccountService accountService;
    private final ClientService clientService;

    public AccountsController(AccountService accountService, ClientService clientService) {
        this.accountService = accountService;
        this.clientService = clientService;
    }

    @GetMapping("/account")
    public List<AccountDTO> getAccounts() {
        return accountService.getAllAccounts().stream().map(AccountDTO::new).collect(toList());
    }

    @GetMapping("/account/{id}")
    public AccountDTO getAccount(@PathVariable long id) {
        return new AccountDTO(accountService.getAccountById(id));
    }

    @PostMapping("/clients/current/accounts")
    public ResponseEntity<Object> createAccount(@RequestParam AccountType accountType, Authentication authentication) {
        Client currentClient = getAuthenticatedClient(authentication);
        long activeAccounts = currentClient.getAccounts().stream().filter(Account::getAccountState).count();

        if (activeAccounts >= MAX_ACTIVE_ACCOUNTS) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You can't create more than 3 active accounts");
        }

        Account account = new Account(
                CardUtils.getAccountNumber(),
                0.0,
                LocalDateTime.now(),
                currentClient,
                accountType,
                true
        );
        accountService.saveAccount(account);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/clients/current/accounts/delete")
    public ResponseEntity<Object> deleteAccount(@RequestParam long accountId, Authentication authentication) {
        Account account = accountService.getAccountById(accountId);
        Client currentClient = getAuthenticatedClient(authentication);

        if (!currentClient.getAccounts().contains(account)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The requested account does not belong to the authenticated client");
        }

        if (account.getBalance() > 0) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You cannot delete an account that still has money");
        }

        account.setAccountState(false);
        accountService.saveAccount(account);

        return ResponseEntity.ok("Account deleted successfully");
    }

    private Client getAuthenticatedClient(Authentication authentication) {
        return clientService.getClientByEmail(authentication.getName());
    }
}
