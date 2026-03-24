package com.mindhub.homebanking.services;

import com.mindhub.homebanking.models.Loan;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface LoanService {
    void saveLoan(Loan loan);

    Loan findLoanById(long id);

    Loan findLoanByName(String name);

    List<Loan> getAllLoans();

    Page<Loan> getAllLoans(Pageable pageable);
}
