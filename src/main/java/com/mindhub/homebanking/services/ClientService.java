package com.mindhub.homebanking.services;

import com.mindhub.homebanking.models.Client;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ClientService {

    List<Client> getAllClients();

    Client getClientById (long id);

    Client getClientByEmail(String email);

    void saveClient(Client client);

    Page<Client> getAllClients(Pageable pageable);
}
