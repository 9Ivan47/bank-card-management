package com.example.bankcards.service;

import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.TransactionType;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class TransactionService {
    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);

    @Autowired
    private TransactionRepository transactionRepository;

    // Запись транзакции перевода
    public void recordTransfer(Card fromCard, Card toCard, BigDecimal amount, User user) {
        logger.info("Recording transfer transaction - From: {}, To: {}, Amount: {}, User: {}",
                fromCard.getId(), toCard.getId(), amount, user.getUsername());

        Transaction transaction = new Transaction(
                fromCard,
                toCard,
                amount,
                TransactionType.TRANSFER,
                String.format("Transfer from card %s to card %s",
                        maskCardNumber(fromCard.getCardNumber()),
                        maskCardNumber(toCard.getCardNumber())),
                user
        );

        transactionRepository.save(transaction);
        logger.debug("Transfer transaction recorded successfully: ID {}", transaction.getId());
    }

    // Получить историю транзакций пользователя
    public Page<Transaction> getUserTransactions(User user, Pageable pageable) {
        logger.info("Fetching transactions for user: {} (page: {}, size: {})",
                user.getUsername(), pageable.getPageNumber(), pageable.getPageSize());

        Page<Transaction> transactions = transactionRepository.findByUser(user, pageable);

        logger.debug("Found {} transactions for user {}", transactions.getNumberOfElements(), user.getUsername());
        return transactions;
    }

    // Получить историю транзакций за период
    public Page<Transaction> getUserTransactionsByPeriod(User user, LocalDateTime startDate,
                                                         LocalDateTime endDate, Pageable pageable) {
        logger.info("Fetching transactions for user: {} from {} to {}",
                user.getUsername(), startDate, endDate);

        Page<Transaction> transactions = transactionRepository.findByUserAndTransactionDateBetween(
                user, startDate, endDate, pageable);

        logger.debug("Found {} transactions for period", transactions.getNumberOfElements());
        return transactions;
    }

    // Получить историю транзакций по карте
    public Page<Transaction> getCardTransactions(Long cardId, Pageable pageable) {
        logger.info("Fetching transactions for card ID: {}", cardId);

        Page<Transaction> transactions = transactionRepository.findByCardId(cardId, pageable);

        logger.debug("Found {} transactions for card {}", transactions.getNumberOfElements(), cardId);
        return transactions;
    }

    // Вспомогательный метод для маскирования номера карты
    private String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return "****";
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }
}