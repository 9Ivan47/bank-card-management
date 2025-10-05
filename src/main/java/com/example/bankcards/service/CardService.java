package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.specification.CardSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class CardService {
    private static final Logger logger = LoggerFactory.getLogger(CardService.class);

    @Autowired
    private CardRepository cardRepository;

    // НОВЫЙ МЕТОД: Пагинация всех карт
    public Page<Card> findAll(Pageable pageable) {
        logger.debug("Fetching all cards with pagination - page: {}, size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        return cardRepository.findAll(pageable);
    }

    // Старый метод оставляем для обратной совместимости
    public List<Card> findAll() {
        logger.debug("Fetching all cards");

        return cardRepository.findAll();
    }

    public Optional<Card> findById(Long id) {
        logger.debug("Fetching card by ID: {}", id);

        Optional<Card> cardOpt = cardRepository.findById(id);

        // ✅ ЕСЛИ КАРТА НАЙДЕНА И ПРОСРОЧЕНА - БЛОКИРУЕМ
        cardOpt.ifPresent(card -> {
            if (isCardExpired(card) && card.getStatus() == CardStatus.ACTIVE) {
                blockExpiredCard(card);
            }
        });

        return cardOpt;
    }

    public Optional<Card> findByCardNumber(String cardNumber) {
        logger.debug("Searching card by number: {}", cardNumber.substring(0, 4) + "****");

        Optional<Card> cardOpt = cardRepository.findByCardNumber(cardNumber);

        // ✅ ЕСЛИ КАРТА НАЙДЕНА И ПРОСРОЧЕНА - БЛОКИРУЕМ
        cardOpt.ifPresent(card -> {
            if (isCardExpired(card) && card.getStatus() == CardStatus.ACTIVE) {
                blockExpiredCard(card);
            }
        });

        return cardOpt;
    }

    public Page<Card> findByUser(User user, Pageable pageable) {
        logger.info("Fetching cards for user: {} (page: {}, size: {})",
                user.getUsername(), pageable.getPageNumber(), pageable.getPageSize());

        return cardRepository.findByUser(user, pageable);
    }

    public Page<Card> findByUserWithSearch(User user, String search, Pageable pageable) {
        logger.info("Searching cards for user: {} with query: '{}'", user.getUsername(), search);

        return cardRepository.findByUserWithSearch(user, search, pageable);
    }

    // ОБНОВЛЕННЫЙ МЕТОД: Расширенная фильтрация карт пользователя через Specification API
    public Page<Card> findByUserWithFilters(User user, CardStatus status, String cardHolder,
                                            LocalDate expiryDateFrom, LocalDate expiryDateTo,
                                            Pageable pageable) {
        logger.info("Filtering cards for user: {} - status: {}, cardHolder: {}, expiryFrom: {}, expiryTo: {}",
                user.getUsername(), status, cardHolder, expiryDateFrom, expiryDateTo);

        // Создаем спецификацию с фильтрами
        Specification<Card> spec = Specification.where(CardSpecification.hasUser(user))
                .and(CardSpecification.hasStatus(status))
                .and(CardSpecification.hasCardHolderLike(cardHolder))
                .and(CardSpecification.expiryDateFrom(expiryDateFrom))
                .and(CardSpecification.expiryDateTo(expiryDateTo));

        return cardRepository.findAll(spec, pageable);
    }

    public List<Card> findByUserAndStatus(User user, CardStatus status) {
        logger.debug("Fetching {} cards for user: {}", status, user.getUsername());

        return cardRepository.findByUserAndStatus(user, status);
    }

    public Card save(Card card) {
        if (card.getId() == null) {
            logger.info("Creating new card for user: {}, holder: {}",
                    card.getUser().getUsername(), card.getCardHolder());
        } else {
            logger.info("Updating card ID: {}, holder: {}, balance: {}",
                    card.getId(), card.getCardHolder(), card.getBalance());
        }
        return cardRepository.save(card);
    }

    public void deleteById(Long id) {
        logger.warn("Deleting card with ID: {}", id);
        cardRepository.deleteById(id);
    }

    public List<Card> findExpiredCards() {
        logger.debug("Searching for expired active cards");
        return cardRepository.findByExpiryDateBeforeAndStatus(LocalDate.now(), CardStatus.ACTIVE);
    }

    @Transactional
    public int blockAllExpiredCardsDirectly() {
        logger.info("Blocking all expired cards directly via SQL");

        // Сначала посчитаем сколько карт будет заблокировано
        List<Card> expiredCards = findExpiredCards();
        logger.info("Found {} expired active cards to block", expiredCards.size());

        // Выполняем массовое обновление
        int updatedCount = cardRepository.blockAllExpiredCards();

        logger.info("Direct SQL update completed: {} cards blocked", updatedCount);
        return updatedCount;
    }

    // МЕТОД ДЛЯ ПРОВЕРКИ И БЛОКИРОВКИ ПРОСРОЧЕННЫХ КАРТ ПОЛЬЗОВАТЕЛЯ
    private void checkAndBlockExpiredCardsForUser(User user) {
        try {
            List<Card> userExpiredCards = cardRepository.findByUserAndExpiryDateBeforeAndStatus(
                    user, LocalDate.now(), CardStatus.ACTIVE);

            for (Card card : userExpiredCards) {
                blockExpiredCard(card);
            }

            if (!userExpiredCards.isEmpty()) {
                logger.warn("Blocked {} expired cards for user {}", userExpiredCards.size(), user.getUsername());
            }
        } catch (Exception e) {
            logger.error("Error checking expired cards for user {}: {}", user.getUsername(), e.getMessage());
        }
    }

    // МЕТОД ДЛЯ ПРОВЕРКИ ВСЕХ ПРОСРОЧЕННЫХ КАРТ
    private void checkAndBlockAllExpiredCards() {
        try {
            List<Card> allExpiredCards = cardRepository.findByExpiryDateBeforeAndStatus(
                    LocalDate.now(), CardStatus.ACTIVE);

            for (Card card : allExpiredCards) {
                blockExpiredCard(card);
            }

            if (!allExpiredCards.isEmpty()) {
                logger.warn("Blocked {} expired cards system-wide", allExpiredCards.size());
            }
        } catch (Exception e) {
            logger.error("Error checking all expired cards: {}", e.getMessage());
        }
    }

    // МЕТОД БЛОКИРОВКИ ПРОСРОЧЕННОЙ КАРТЫ
    private void blockExpiredCard(Card card) {
        card.setStatus(CardStatus.EXPIRED);
        cardRepository.save(card);
        logger.warn("Card ID {} blocked due to expiration. Holder: {}, Expiry: {}",
                card.getId(), card.getCardHolder(), card.getExpiryDate());
    }

    // ПРОВЕРКА ПРОСРОЧЕНА ЛИ КАРТА
    private boolean isCardExpired(Card card) {
        return card.getExpiryDate().isBefore(LocalDate.now());
    }
}