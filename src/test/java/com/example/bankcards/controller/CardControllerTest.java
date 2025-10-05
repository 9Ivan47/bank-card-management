package com.example.bankcards.controller;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.UserService;
import com.example.bankcards.util.CardMasker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardControllerTest {

    @Mock
    private CardService cardService;

    @Mock
    private UserService userService;

    @Mock
    private CardMasker cardMasker;

    @InjectMocks
    private CardController cardController;

    private User createTestUser() {
        User user = new User();
        user.setId(1L);
        user.setUsername("testuser");
        return user;
    }

    private Card createTestCard(User user) {
        Card card = new Card();
        card.setId(1L);
        card.setCardNumber("4111111111111111");
        card.setCardHolder("TEST USER");
        card.setExpiryDate(LocalDate.now().plusYears(1));
        card.setBalance(BigDecimal.valueOf(1000));
        card.setStatus(CardStatus.ACTIVE);
        card.setUser(user);
        return card;
    }

    @Test
    void checkExpiredCards_ShouldReturnBlockedCount() {
        // Given
        when(cardService.blockAllExpiredCardsDirectly()).thenReturn(2);

        // When
        ResponseEntity<Map<String, Object>> response = cardController.checkAndBlockExpiredCards();

        // Then
        assertEquals(200, response.getStatusCodeValue());
        assertTrue(response.getBody().containsKey("blockedCount"));
        assertEquals(2, response.getBody().get("blockedCount"));
        verify(cardService).blockAllExpiredCardsDirectly();
    }

    @Test
    void checkExpiredCards_ShouldReturnCorrectMessage() {
        // Given
        when(cardService.blockAllExpiredCardsDirectly()).thenReturn(1);

        // When
        ResponseEntity<Map<String, Object>> response = cardController.checkAndBlockExpiredCards();

        // Then
        Map<String, Object> body = response.getBody();
        assertEquals("Expired cards check completed", body.get("message"));
        assertTrue(body.containsKey("timestamp"));
    }
}