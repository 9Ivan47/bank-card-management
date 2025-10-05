package com.example.bankcards.entity;

public enum TransactionType {
    TRANSFER,      // Перевод между картами
    PAYMENT,       // Платеж
    DEPOSIT,       // Пополнение
    WITHDRAWAL     // Снятие
}