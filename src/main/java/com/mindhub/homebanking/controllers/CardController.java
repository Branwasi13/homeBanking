package com.mindhub.homebanking.controllers;


import com.mindhub.homebanking.dtos.CardDTO;
import com.mindhub.homebanking.dtos.PageResponse;
import com.mindhub.homebanking.models.Card;
import com.mindhub.homebanking.models.CardColor;
import com.mindhub.homebanking.models.CardType;
import com.mindhub.homebanking.models.Client;
import com.mindhub.homebanking.services.CardService;
import com.mindhub.homebanking.services.ClientService;
import com.mindhub.homebanking.utils.CardUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

import static java.util.stream.Collectors.toList;

@RestController
public class CardController {
    private static final long MAX_CARDS_PER_TYPE = 3;

    private final ClientService clientService;
    private final CardService cardService;

    public CardController(ClientService clientService, CardService cardService) {
        this.clientService = clientService;
        this.cardService = cardService;
    }

    @PostMapping("/api/clients/current/cards")
    public ResponseEntity<Object> createCards(@RequestParam CardColor cardColor, @RequestParam CardType cardType, Authentication authentication) {
        Client currentClient = getAuthenticatedClient(authentication);

        if (cardType == null || cardColor == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Missing data");
        }

        long activeCardsByType = currentClient.getCards().stream()
                .filter(card -> card.getCardType().equals(cardType) && card.isStateOfCards())
                .count();
        if (activeCardsByType >= MAX_CARDS_PER_TYPE) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You can only create 3 active cards per type");
        }

        boolean duplicatedColor = currentClient.getCards().stream()
                .anyMatch(card -> card.getCardColor().equals(cardColor)
                        && card.getCardType().equals(cardType)
                        && card.isStateOfCards());
        if (duplicatedColor) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Each active card type must use a different color");
        }

        Card card = new Card(
                currentClient,
                currentClient.toString(),
                cardType,
                cardColor,
                CardUtils.getCardNumber(),
                CardUtils.getCvv(),
                LocalDateTime.now(),
                LocalDateTime.now().plusYears(5),
                true
        );
        cardService.saveCard(card);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @PatchMapping("/api/clients/current/cards/state")
    public ResponseEntity<Object> deleteCards(@RequestParam String number, Authentication authentication) {
        Client currentClient = getAuthenticatedClient(authentication);
        Card card = cardService.getCardByNumber(number);

        if (card == null) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Missing card number");
        }

        if (!currentClient.getCards().contains(card)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("The requested card was not found for this client");
        }

        card.setStateOfCards(false);
        cardService.saveCard(card);
        return ResponseEntity.ok("Card deleted successfully");
    }

    @GetMapping("/api/cards")
    public List<CardDTO> getLoans() {
        return cardService.getAllCards().stream().map(CardDTO::new).collect(toList());
    }

    @GetMapping("/api/cards/paged")
    public PageResponse<CardDTO> getCardsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Card> cardsPage = cardService.getAllCards(pageable);
        Page<CardDTO> dtoPage = cardsPage.map(CardDTO::new);
        return new PageResponse<>(dtoPage);
    }

    private Client getAuthenticatedClient(Authentication authentication) {
        return clientService.getClientByEmail(authentication.getName());
    }
}
