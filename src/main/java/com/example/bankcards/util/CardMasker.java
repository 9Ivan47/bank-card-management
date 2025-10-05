package com.example.bankcards.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CardMasker {

    @Autowired
    private EncryptionUtil encryptionUtil;

    public String maskCardNumber(String cardNumber) {
        if (cardNumber == null) {
            return "**** **** **** ****";
        }

        try {
            // Пытаемся расшифровать (если зашифровано)
            String decrypted = encryptionUtil.decrypt(cardNumber);
            if (decrypted.length() >= 4) {
                String lastFour = decrypted.substring(decrypted.length() - 4);
                return "**** **** **** " + lastFour;
            }
        } catch (Exception e) {
            // Если не зашифровано, показываем последние 4 цифры
            if (cardNumber.length() >= 4) {
                String lastFour = cardNumber.substring(cardNumber.length() - 4);
                return "**** **** **** " + lastFour;
            }
        }

        return "**** **** **** ****";
    }

    public String encryptCardNumber(String plainCardNumber) {
        return encryptionUtil.encrypt(plainCardNumber);
    }

    public boolean isValidCardNumber(String cardNumber) {
        return cardNumber != null && cardNumber.matches("\\d{16}");
    }
}