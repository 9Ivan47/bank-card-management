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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private TransferService transferService;

    private User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        return user;
    }

    private Card createTestCard(User user, Long id, BigDecimal balance) {
        Card card = new Card();
        card.setId(id);
        card.setCardNumber("411111111111111" + id);
        card.setCardHolder("TEST USER");
        card.setExpiryDate(LocalDate.now().plusYears(1));
        card.setBalance(balance);
        card.setStatus(CardStatus.ACTIVE);
        card.setUser(user);
        return card;
    }

    @Test
    void transferBetweenUserCards_ShouldTransferSuccessfully() {
        // Given
        User user = createTestUser();

        Card fromCard = createTestCard(user, 1L, BigDecimal.valueOf(1000));
        Card toCard = createTestCard(user, 2L, BigDecimal.valueOf(500));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        // When
        transferService.transferBetweenUserCards(user, 1L, 2L, BigDecimal.valueOf(100));

        // Then
        assertEquals(BigDecimal.valueOf(900), fromCard.getBalance());
        assertEquals(BigDecimal.valueOf(600), toCard.getBalance());
        verify(cardRepository, times(2)).save(any(Card.class));
        verify(transactionService).recordTransfer(any(), any(), any(), any());
    }

    @Test
    void transferBetweenUserCards_ShouldThrowException_WhenInsufficientFunds() {
        // Given
        User user = createTestUser();

        Card fromCard = createTestCard(user, 1L, BigDecimal.valueOf(50));
        Card toCard = createTestCard(user, 2L, BigDecimal.valueOf(500));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        // When & Then
        assertThrows(RuntimeException.class, () ->
                transferService.transferBetweenUserCards(user, 1L, 2L, BigDecimal.valueOf(100))
        );
    }

    @Test
    void transferBetweenUserCards_ShouldThrowException_WhenCardsNotBelongToUser() {
        // Given
        User user1 = createTestUser();
        user1.setId(1L);

        User user2 = new User();
        user2.setId(2L);
        user2.setUsername("otheruser");

        Card fromCard = createTestCard(user1, 1L, BigDecimal.valueOf(1000));
        Card toCard = createTestCard(user2, 2L, BigDecimal.valueOf(500));

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        // When & Then
        assertThrows(RuntimeException.class, () ->
                transferService.transferBetweenUserCards(user1, 1L, 2L, BigDecimal.valueOf(100))
        );
    }

    @Test
    void transferBetweenUserCards_ShouldThrowException_WhenCardNotActive() {
        // Given
        User user = createTestUser();

        Card fromCard = createTestCard(user, 1L, BigDecimal.valueOf(1000));
        Card toCard = createTestCard(user, 2L, BigDecimal.valueOf(500));
        toCard.setStatus(CardStatus.BLOCKED); // Карта заблокирована

        when(cardRepository.findById(1L)).thenReturn(Optional.of(fromCard));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(toCard));

        // When & Then
        assertThrows(RuntimeException.class, () ->
                transferService.transferBetweenUserCards(user, 1L, 2L, BigDecimal.valueOf(100))
        );
    }
}