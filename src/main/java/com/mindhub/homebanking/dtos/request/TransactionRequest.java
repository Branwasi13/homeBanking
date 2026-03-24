package com.mindhub.homebanking.dtos.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

public class TransactionRequest {
    
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;
    
    @NotBlank(message = "Description is required")
    private String description;
    
    @NotBlank(message = "Origin account is required")
    private String originAccount;
    
    @NotBlank(message = "Destiny account is required")
    private String destinyAccount;

    public TransactionRequest() {}

    public TransactionRequest(Double amount, String description, String originAccount, String destinyAccount) {
        this.amount = amount;
        this.description = description;
        this.originAccount = originAccount;
        this.destinyAccount = destinyAccount;
    }

    public Double getAmount() { return amount; }
    public String getDescription() { return description; }
    public String getOriginAccount() { return originAccount; }
    public String getDestinyAccount() { return destinyAccount; }
}
