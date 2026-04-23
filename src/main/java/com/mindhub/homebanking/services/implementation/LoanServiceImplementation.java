package com.mindhub.homebanking.services.implementation;

import com.mindhub.homebanking.models.Loan;
import com.mindhub.homebanking.repositories.LoanRepository;
import com.mindhub.homebanking.services.LoanService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LoanServiceImplementation implements LoanService {
    private final LoanRepository loanRepository;

    public LoanServiceImplementation(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    @Override
    public void saveLoan(Loan loan) {
        loanRepository.save(loan);
    }

    @Override
    public Loan findLoanById(long id) {
        return loanRepository.findById(id);
    }

    @Override
    public Loan findLoanByName(String name) {
        return loanRepository.findByName(name);
    }

    @Override
    public List<Loan> getAllLoans() {
        return loanRepository.findAll();
    }

    @Override
    public Page<Loan> getAllLoans(Pageable pageable) {
        return loanRepository.findAll(pageable);
    }
}
