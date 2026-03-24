package com.mindhub.homebanking.dtos.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.List;

public class CreateLoanRequest {
    
    @NotBlank(message = "Loan name is required")
    private String name;
    
    @NotNull(message = "Max amount is required")
    @Positive(message = "Max amount must be positive")
    private Double maxAmount;
    
    @NotNull(message = "Payments are required")
    private List<Integer> payments;

    public CreateLoanRequest() {}

    public CreateLoanRequest(String name, Double maxAmount, List<Integer> payments) {
        this.name = name;
        this.maxAmount = maxAmount;
        this.payments = payments;
    }

    public String getName() { return name; }
    public Double getMaxAmount() { return maxAmount; }
    public List<Integer> getPayments() { return payments; }
}
