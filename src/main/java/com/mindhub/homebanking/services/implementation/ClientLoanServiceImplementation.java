package com.mindhub.homebanking.services.implementation;

import com.mindhub.homebanking.models.ClientLoan;
import com.mindhub.homebanking.repositories.ClientLoanRepository;
import com.mindhub.homebanking.services.ClientLoanService;
import org.springframework.stereotype.Service;

@Service
public class ClientLoanServiceImplementation implements ClientLoanService {
    private final ClientLoanRepository clientLoanRepository;

    public ClientLoanServiceImplementation(ClientLoanRepository clientLoanRepository) {
        this.clientLoanRepository = clientLoanRepository;
    }

    @Override
    public void saveClientLoan(ClientLoan clientLoan) {
        clientLoanRepository.save(clientLoan);
    }
}
