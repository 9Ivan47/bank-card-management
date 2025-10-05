package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.CardRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class TransferService {
    private static final Logger logger = LoggerFactory.getLogger(TransferService.class);

    @Autowired
    private CardRepository cardRepository;

    @Autowired
    private TransactionService transactionService;

    @Transactional
    public void transferBetweenUserCards(User user, Long fromCardId, Long toCardId, BigDecimal amount) {
        logger.info("TransferService: Transfer initiated by user: {} - fromCard: {}, toCard: {}, amount: {}",
                user.getUsername(), fromCardId, toCardId, amount);

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            logger.warn("TransferService: Invalid transfer amount: {}", amount);
            throw new RuntimeException("Transfer amount must be positive");
        }

        Card fromCard = cardRepository.findById(fromCardId)
                .orElseThrow(() -> {
                    logger.error("TransferService: Source card not found: {}", fromCardId);
                    return new RuntimeException("Source card not found");
                });
        Card toCard = cardRepository.findById(toCardId)
                .orElseThrow(() -> {
                    logger.error("TransferService: Destination card not found: {}", toCardId);
                    return new RuntimeException("Destination card not found");
                });

        // Проверка, что обе карты принадлежат пользователю
        if (!fromCard.getUser().getId().equals(user.getId()) ||
                !toCard.getUser().getId().equals(user.getId())) {
            logger.warn("TransferService: Transfer access denied - cards don't belong to user. User: {}, FromCardUser: {}, ToCardUser: {}",
                    user.getId(), fromCard.getUser().getId(), toCard.getUser().getId());
            throw new RuntimeException("Cards must belong to the same user");
        }

        // Проверка достаточности средств
        if (fromCard.getBalance().compareTo(amount) < 0) {
            logger.warn("TransferService: Insufficient funds - FromCardBalance: {}, TransferAmount: {}",
                    fromCard.getBalance(), amount);
            throw new RuntimeException("Insufficient funds");
        }

        // Проверка статуса карт
        if (!fromCard.getStatus().equals(CardStatus.ACTIVE) ||
                !toCard.getStatus().equals(CardStatus.ACTIVE)) {
            logger.warn("TransferService: Transfer failed - card not active. FromCardStatus: {}, ToCardStatus: {}",
                    fromCard.getStatus(), toCard.getStatus());
            throw new RuntimeException("Both cards must be active");
        }

        // Выполнение перевода
        logger.info("TransferService: Executing transfer - FromCard: {} (balance: {}), ToCard: {} (balance: {}), Amount: {}",
                fromCard.getId(), fromCard.getBalance(), toCard.getId(), toCard.getBalance(), amount);

        fromCard.setBalance(fromCard.getBalance().subtract(amount));
        toCard.setBalance(toCard.getBalance().add(amount));

        cardRepository.save(fromCard);
        cardRepository.save(toCard);

        // ✅ ЗАПИСЫВАЕМ ТРАНЗАКЦИЮ В ИСТОРИЮ
        transactionService.recordTransfer(fromCard, toCard, amount, user);

        logger.info("TransferService: Transfer completed successfully - New balances: FromCard: {}, ToCard: {}",
                fromCard.getBalance(), toCard.getBalance());
    }
}