package com.example.bankcards.service;

import com.example.bankcards.entity.*;
import com.example.bankcards.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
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
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private TransactionService transactionService;

    private User testUser;
    private Card fromCard;
    private Card toCard;
    private Transaction testTransaction;

    @BeforeEach
    void setUp() {
        // Создаем тестового пользователя
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");

        Set<Role> roles = new HashSet<>();
        roles.add(Role.ROLE_USER);
        testUser.setRoles(roles);

        // Создаем тестовые карты
        fromCard = new Card();
        fromCard.setId(1L);
        fromCard.setCardNumber("1234567812345678");
        fromCard.setCardHolder("John Doe");
        fromCard.setUser(testUser);

        toCard = new Card();
        toCard.setId(2L);
        toCard.setCardNumber("8765432187654321");
        toCard.setCardHolder("Jane Smith");
        toCard.setUser(testUser);

        // Создаем тестовую транзакцию
        testTransaction = new Transaction();
        testTransaction.setId(1L);
        testTransaction.setFromCard(fromCard);
        testTransaction.setToCard(toCard);
        testTransaction.setAmount(new BigDecimal("100.00"));
        testTransaction.setType(TransactionType.TRANSFER);
        testTransaction.setDescription("Transfer from card **** **** **** 5678 to card **** **** **** 4321");
        testTransaction.setTransactionDate(LocalDateTime.now());
        testTransaction.setUser(testUser);
    }

    @Test
    void recordTransfer_ShouldSaveTransaction() {
        // Given
        BigDecimal amount = new BigDecimal("50.00");

        // When
        transactionService.recordTransfer(fromCard, toCard, amount, testUser);

        // Then
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    void recordTransfer_ShouldCreateCorrectTransaction() {
        // Given
        BigDecimal amount = new BigDecimal("75.50");
        when(transactionRepository.save(any(Transaction.class))).thenReturn(testTransaction);

        // When
        transactionService.recordTransfer(fromCard, toCard, amount, testUser);

        // Then
        verify(transactionRepository).save(argThat(transaction ->
                transaction.getFromCard().equals(fromCard) &&
                        transaction.getToCard().equals(toCard) &&
                        transaction.getAmount().equals(amount) &&
                        transaction.getType() == TransactionType.TRANSFER &&
                        transaction.getUser().equals(testUser) &&
                        transaction.getDescription().contains("Transfer from card") &&
                        transaction.getDescription().contains("to card") &&
                        transaction.getTransactionDate() != null
        ));
    }

    @Test
    void getUserTransactions_ShouldReturnUserTransactions() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        List<Transaction> transactions = Collections.singletonList(testTransaction);
        Page<Transaction> expectedPage = new PageImpl<>(transactions, pageable, transactions.size());

        when(transactionRepository.findByUser(testUser, pageable)).thenReturn(expectedPage);

        // When
        Page<Transaction> result = transactionService.getUserTransactions(testUser, pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals(testTransaction, result.getContent().get(0));
        verify(transactionRepository, times(1)).findByUser(testUser, pageable);
    }

    @Test
    void getUserTransactions_ShouldReturnEmptyPage_WhenNoTransactions() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(transactionRepository.findByUser(testUser, pageable)).thenReturn(emptyPage);

        // When
        Page<Transaction> result = transactionService.getUserTransactions(testUser, pageable);

        // Then
        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
        assertEquals(0, result.getTotalElements());
    }

    @Test
    void getUserTransactionsByPeriod_ShouldReturnFilteredTransactions() {
        // Given
        LocalDateTime startDate = LocalDateTime.now().minusDays(7);
        LocalDateTime endDate = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, 10);
        List<Transaction> transactions = Collections.singletonList(testTransaction);
        Page<Transaction> expectedPage = new PageImpl<>(transactions, pageable, transactions.size());

        when(transactionRepository.findByUserAndTransactionDateBetween(
                testUser, startDate, endDate, pageable))
                .thenReturn(expectedPage);

        // When
        Page<Transaction> result = transactionService.getUserTransactionsByPeriod(
                testUser, startDate, endDate, pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(transactionRepository, times(1))
                .findByUserAndTransactionDateBetween(testUser, startDate, endDate, pageable);
    }

    @Test
    void getCardTransactions_ShouldReturnCardTransactions() {
        // Given
        Long cardId = 1L;
        Pageable pageable = PageRequest.of(0, 10);
        List<Transaction> transactions = Collections.singletonList(testTransaction);
        Page<Transaction> expectedPage = new PageImpl<>(transactions, pageable, transactions.size());

        when(transactionRepository.findByCardId(cardId, pageable)).thenReturn(expectedPage);

        // When
        Page<Transaction> result = transactionService.getCardTransactions(cardId, pageable);

        // Then
        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        verify(transactionRepository, times(1)).findByCardId(cardId, pageable);
    }

    @Test
    void getCardTransactions_ShouldHandleNonExistentCard() {
        // Given
        Long nonExistentCardId = 999L;
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(transactionRepository.findByCardId(nonExistentCardId, pageable)).thenReturn(emptyPage);

        // When
        Page<Transaction> result = transactionService.getCardTransactions(nonExistentCardId, pageable);

        // Then
        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    void maskCardNumber_ShouldMaskCorrectly() {
        // Given
        BigDecimal amount = new BigDecimal("25.00");

        // When
        transactionService.recordTransfer(fromCard, toCard, amount, testUser);

        // Then - проверяем что метод recordTransfer вызывает save с правильным описанием
        verify(transactionRepository).save(argThat(transaction ->
                transaction.getDescription().contains("**** **** **** 5678") && // Маскированный номер fromCard
                        transaction.getDescription().contains("**** **** **** 4321")   // Маскированный номер toCard
        ));
    }

    @Test
    void maskCardNumber_ShouldHandleShortCardNumber() {
        // Given
        Card shortCard = new Card();
        shortCard.setId(3L);
        shortCard.setCardNumber("123"); // Короткий номер карты
        shortCard.setCardHolder("Test Holder");
        shortCard.setUser(testUser);

        // When
        transactionService.recordTransfer(shortCard, toCard, BigDecimal.ONE, testUser);

        // Then - должен работать без ошибок
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    void maskCardNumber_ShouldHandleNullCardNumber() {
        // Given
        Card nullCardNumberCard = new Card();
        nullCardNumberCard.setId(4L);
        nullCardNumberCard.setCardNumber(null); // null номер карты
        nullCardNumberCard.setCardHolder("Test Holder");
        nullCardNumberCard.setUser(testUser);

        // When
        transactionService.recordTransfer(nullCardNumberCard, toCard, BigDecimal.ONE, testUser);

        // Then - должен работать без ошибок
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    void getUserTransactionsByPeriod_ShouldHandleEmptyPeriod() {
        // Given
        LocalDateTime startDate = LocalDateTime.now().plusDays(1); // Будущая дата
        LocalDateTime endDate = LocalDateTime.now().plusDays(2);
        Pageable pageable = PageRequest.of(0, 10);
        Page<Transaction> emptyPage = new PageImpl<>(Collections.emptyList(), pageable, 0);

        when(transactionRepository.findByUserAndTransactionDateBetween(
                testUser, startDate, endDate, pageable))
                .thenReturn(emptyPage);

        // When
        Page<Transaction> result = transactionService.getUserTransactionsByPeriod(
                testUser, startDate, endDate, pageable);

        // Then
        assertNotNull(result);
        assertTrue(result.getContent().isEmpty());
    }

    @Test
    void recordTransfer_ShouldHandleZeroAmount() {
        // Given
        BigDecimal zeroAmount = BigDecimal.ZERO;

        // When
        transactionService.recordTransfer(fromCard, toCard, zeroAmount, testUser);

        // Then
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    void recordTransfer_ShouldHandleLargeAmount() {
        // Given
        BigDecimal largeAmount = new BigDecimal("999999.99");

        // When
        transactionService.recordTransfer(fromCard, toCard, largeAmount, testUser);

        // Then
        verify(transactionRepository, times(1)).save(any(Transaction.class));
    }

    @Test
    void recordTransfer_ShouldCreateTransactionWithCorrectDescription() {
        // Given
        BigDecimal amount = new BigDecimal("150.75");
        when(transactionRepository.save(any(Transaction.class))).thenReturn(testTransaction);

        // When
        transactionService.recordTransfer(fromCard, toCard, amount, testUser);

        // Then
        verify(transactionRepository).save(argThat(transaction ->
                transaction.getDescription().equals("Transfer from card **** **** **** 5678 to card **** **** **** 4321") ||
                        transaction.getDescription().contains("Transfer from card") &&
                                transaction.getDescription().contains("to card")
        ));
    }
}