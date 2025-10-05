package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.util.EncryptionUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CardEncryptionService {

    @Autowired
    private CardService cardService;

    @Autowired
    private EncryptionUtil encryptionUtil;

    public String encryptAllCards() {
        try {
            List<Card> cards = cardService.findAll();
            int encryptedCount = 0;

            for (Card card : cards) {
                String cardNumber = card.getCardNumber();

                // Шифруем только если номер состоит из 16 цифр
                if (cardNumber != null && cardNumber.matches("\\d{16}")) {
                    String encryptedNumber = encryptionUtil.encrypt(cardNumber);
                    card.setCardNumber(encryptedNumber);
                    cardService.save(card);
                    encryptedCount++;
                    System.out.println("Encrypted card ID: " + card.getId());
                }
            }

            return "Successfully encrypted " + encryptedCount + " cards";

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}