package com.mindhub.homebanking.dtos.request;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;

public class PaymentsRequest {
    
    @NotBlank(message = "Card number is required")
    @Pattern(regexp = "\\d{16}", message = "Card number must be 16 digits")
    private String number;
    
    @NotBlank(message = "Card holder is required")
    private String cardHolder;
    
    @NotBlank(message = "CVV is required")
    @Pattern(regexp = "\\d{3,4}", message = "CVV must be 3 or 4 digits")
    private String cvv;
    
    @NotBlank(message = "Thru date is required")
    private String thruDate;
    
    @NotNull(message = "Amount is required")
    @Positive(message = "Amount must be positive")
    private Double amount;
    
    @NotBlank(message = "Description is required")
    private String description;

    public PaymentsRequest() {}

    public PaymentsRequest(String number, String cardHolder, String cvv, String thruDate, Double amount, String description) {
        this.number = number;
        this.cardHolder = cardHolder;
        this.cvv = cvv;
        this.thruDate = thruDate;
        this.amount = amount;
        this.description = description;
    }

    public String getNumber() { return number; }
    public String getCardHolder() { return cardHolder; }
    public String getCvv() { return cvv; }
    public String getThruDate() { return thruDate; }
    public Double getAmount() { return amount; }
    public String getDescription() { return description; }
}
