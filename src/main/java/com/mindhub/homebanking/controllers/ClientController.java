package com.mindhub.homebanking.controllers;

import com.mindhub.homebanking.dtos.ClientDTO;
import com.mindhub.homebanking.dtos.PageResponse;
import com.mindhub.homebanking.dtos.request.ClientRegisterRequest;
import com.mindhub.homebanking.models.Account;
import com.mindhub.homebanking.models.AccountType;
import com.mindhub.homebanking.models.Client;
import com.mindhub.homebanking.services.AccountService;
import com.mindhub.homebanking.services.ClientService;
import com.mindhub.homebanking.utils.CardUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static java.util.stream.Collectors.toList;


@RestController
public class ClientController {
    private final ClientService clientService;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;

    public ClientController(ClientService clientService, AccountService accountService, PasswordEncoder passwordEncoder) {
        this.clientService = clientService;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/api/clients")
    public List<ClientDTO> getClients() {
        return clientService.getAllClients().stream().map(ClientDTO::new).collect(toList());
    }

    @GetMapping("/api/clients/paged")
    public PageResponse<ClientDTO> getClientsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clientsPage = clientService.getAllClients(pageable);
        Page<ClientDTO> dtoPage = clientsPage.map(ClientDTO::new);
        return new PageResponse<>(dtoPage);
    }

    @GetMapping("/api/clients/{id}")
    public ClientDTO getClient(@PathVariable long id) {
        return new ClientDTO(clientService.getClientById(id));
    }


    @PostMapping("/api/clients")
    public ResponseEntity<Object> register(@Validated @RequestBody ClientRegisterRequest request) {
        if (clientService.getClientByEmail(request.getEmail()) != null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Email already in use");
        }

        Client newClient = new Client(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                passwordEncoder.encode(request.getPassword())
        );

        clientService.saveClient(newClient);

        Account account = new Account(
                CardUtils.getAccountNumber(),
                0.0,
                LocalDateTime.now(),
                newClient,
                AccountType.CURRENT,
                true
        );
        accountService.saveAccount(account);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/api/clients/current")
    public ClientDTO getClientsCurrent(Authentication authentication) {
        return new ClientDTO(clientService.getClientByEmail(authentication.getName()));
    }

}
