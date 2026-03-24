package com.mindhub.homebanking.dtos.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

public class LoanApplicationRequest {
    
    @NotNull(message = "Loan ID is required")
    private Long id;
    
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;
    
    @NotNull(message = "Payments is required")
    private Integer payments;
    
    @NotBlank(message = "Destiny account is required")
    private String destinyAccount;

    public LoanApplicationRequest() {}

    public LoanApplicationRequest(Long id, Double amount, Integer payments, String destinyAccount) {
        this.id = id;
        this.amount = amount;
        this.payments = payments;
        this.destinyAccount = destinyAccount;
    }

    public Long getId() { return id; }
    public Double getAmount() { return amount; }
    public Integer getPayments() { return payments; }
    public String getDestinyAccount() { return destinyAccount; }
}
