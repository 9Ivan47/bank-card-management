package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.CardRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private CardService cardService;

    private User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("password");
        user.setFirstName("Test");
        user.setLastName("User");
        return user;
    }

    private Card createTestCard(User user) {
        Card card = new Card();
        card.setId(1L);
        card.setCardNumber("4111111111111111");
        card.setCardHolder("TEST USER");
        card.setExpiryDate(LocalDate.now().plusYears(1)); // Будущая дата
        card.setBalance(BigDecimal.valueOf(1000));
        card.setStatus(CardStatus.ACTIVE);
        card.setUser(user);
        return card;
    }

    @Test
    void findById_ShouldReturnCard_WhenCardExists() {
        // Given
        Long cardId = 1L;
        User user = createTestUser();
        Card card = createTestCard(user);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));

        // When
        Optional<Card> result = cardService.findById(cardId);

        // Then
        assertTrue(result.isPresent());
        assertEquals(cardId, result.get().getId());
        assertEquals("TEST USER", result.get().getCardHolder());
        verify(cardRepository).findById(cardId);
    }

    @Test
    void findByUser_ShouldReturnUserCards() {
        // Given
        User user = createTestUser();
        Pageable pageable = PageRequest.of(0, 10);

        Card card1 = createTestCard(user);
        Card card2 = createTestCard(user);
        card2.setId(2L);

        Page<Card> cardPage = new PageImpl<>(Arrays.asList(card1, card2));
        when(cardRepository.findByUser(user, pageable)).thenReturn(cardPage);

        // When
        Page<Card> result = cardService.findByUser(user, pageable);

        // Then
        assertEquals(2, result.getContent().size());
        verify(cardRepository).findByUser(user, pageable);
    }

    @Test
    void save_ShouldSaveCard() {
        // Given
        User user = createTestUser();
        Card card = createTestCard(user);

        when(cardRepository.save(card)).thenReturn(card);

        // When
        Card result = cardService.save(card);

        // Then
        assertNotNull(result);
        assertEquals("TEST USER", result.getCardHolder());
        assertEquals(user, result.getUser());
        verify(cardRepository).save(card);
    }

    @Test
    void blockAllExpiredCardsDirectly_ShouldBlockExpiredCards() {
        // Given
        User user = createTestUser();
        Card expiredCard = createTestCard(user);
        expiredCard.setExpiryDate(LocalDate.now().minusDays(1)); // Просроченная карта
        expiredCard.setStatus(CardStatus.ACTIVE);

        List<Card> expiredCards = Arrays.asList(expiredCard);
        when(cardRepository.findByExpiryDateBeforeAndStatus(any(), any())).thenReturn(expiredCards);
        when(cardRepository.blockAllExpiredCards()).thenReturn(1);

        // When
        int result = cardService.blockAllExpiredCardsDirectly();

        // Then
        assertEquals(1, result);
        verify(cardRepository).blockAllExpiredCards();
    }
}