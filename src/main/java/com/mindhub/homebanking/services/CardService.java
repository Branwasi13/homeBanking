package com.mindhub.homebanking.services;

import com.mindhub.homebanking.models.Card;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;


public interface CardService {

    void saveCard(Card card);

    Card getCardById(Long id);

    Card getCardByNumber(String number);

    List<Card> getAllCards();

    Page<Card> getAllCards(Pageable pageable);
}
