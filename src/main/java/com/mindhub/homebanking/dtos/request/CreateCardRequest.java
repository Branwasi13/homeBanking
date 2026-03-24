package com.mindhub.homebanking.dtos.request;

import javax.validation.constraints.NotBlank;

public class CreateCardRequest {
    
    @NotBlank(message = "Card type is required")
    private String cardType;
    
    @NotBlank(message = "Card color is required")
    private String cardColor;

    public CreateCardRequest() {}

    public CreateCardRequest(String cardType, String cardColor) {
        this.cardType = cardType;
        this.cardColor = cardColor;
    }

    public String getCardType() { return cardType; }
    public String getCardColor() { return cardColor; }
}
