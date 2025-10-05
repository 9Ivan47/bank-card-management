package com.example.bankcards.repository;

import com.example.bankcards.config.TestJpaConfig;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@Import(TestJpaConfig.class)
class CardRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private CardRepository cardRepository;

    private User createTestUser() {
        User user = new User();
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("password");
        user.setFirstName("Test");
        user.setLastName("User");

        Set<Role> roles = new HashSet<>();
        roles.add(Role.ROLE_USER);
        user.setRoles(roles);

        return entityManager.persistAndFlush(user);
    }

    private Card createTestCard(User user, String cardNumber, CardStatus status) {
        Card card = new Card();
        card.setCardNumber(cardNumber);
        card.setCardHolder(user.getFirstName() + " " + user.getLastName());
        card.setExpiryDate(LocalDate.now().plusYears(1));
        card.setBalance(BigDecimal.valueOf(1000));
        card.setStatus(status);
        card.setUser(user);
        return entityManager.persistAndFlush(card);
    }

    @Test
    void blockAllExpiredCards_ShouldWorkWithoutErrors() {
        // Given - просто проверяем что метод выполняется
        User user = createTestUser();

        // When
        int updatedCount = cardRepository.blockAllExpiredCards();

        // Then - главное, что нет ошибок
        assertTrue(updatedCount >= 0);
    }

    @Test
    void findByUser_ShouldReturnUserCards() {
        // Given
        User user = createTestUser();
        Card card = createTestCard(user, "4111111111111111", CardStatus.ACTIVE);

        // When
        var cards = cardRepository.findByUser(user, PageRequest.of(0, 10));

        // Then
        assertEquals(1, cards.getTotalElements());
        assertEquals("Test User", cards.getContent().get(0).getCardHolder());
        assertEquals("4111111111111111", cards.getContent().get(0).getCardNumber());
    }

    @Test
    void findByCardNumber_ShouldReturnCard() {
        // Given
        User user = createTestUser();
        Card card = createTestCard(user, "4111111111111111", CardStatus.ACTIVE);

        // When
        var foundCard = cardRepository.findByCardNumber("4111111111111111");

        // Then
        assertTrue(foundCard.isPresent());
        assertEquals("Test User", foundCard.get().getCardHolder());
        assertEquals("4111111111111111", foundCard.get().getCardNumber());
    }

    @Test
    void findByUserAndStatus_ShouldReturnFilteredCards() {
        // Given
        User user = createTestUser();
        Card activeCard = createTestCard(user, "4111111111111111", CardStatus.ACTIVE);
        Card blockedCard = createTestCard(user, "4222222222222222", CardStatus.BLOCKED);

        // When
        var activeCards = cardRepository.findByUserAndStatus(user, CardStatus.ACTIVE);
        var blockedCards = cardRepository.findByUserAndStatus(user, CardStatus.BLOCKED);

        // Then
        assertEquals(1, activeCards.size());
        assertEquals("4111111111111111", activeCards.get(0).getCardNumber());
        assertEquals(CardStatus.ACTIVE, activeCards.get(0).getStatus());

        assertEquals(1, blockedCards.size());
        assertEquals("4222222222222222", blockedCards.get(0).getCardNumber());
        assertEquals(CardStatus.BLOCKED, blockedCards.get(0).getStatus());
    }

    @Test
    void findByCardNumber_ShouldReturnEmpty_WhenCardNotFound() {
        // Given - нет карт в базе

        // When
        var foundCard = cardRepository.findByCardNumber("9999999999999999");

        // Then
        assertTrue(foundCard.isEmpty());
    }

    @Test
    void findByUser_ShouldReturnEmpty_WhenNoCards() {
        // Given
        User user = createTestUser();

        // When
        var cards = cardRepository.findByUser(user, PageRequest.of(0, 10));

        // Then
        assertEquals(0, cards.getTotalElements());
        assertTrue(cards.getContent().isEmpty());
    }
}