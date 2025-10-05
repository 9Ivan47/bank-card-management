package com.example.bankcards.controller;

import com.example.bankcards.dto.TransactionDTO;
import com.example.bankcards.entity.Transaction;
import com.example.bankcards.entity.User;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.TransactionService;
import com.example.bankcards.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/transactions")
@SecurityRequirement(name = "bearerAuth")
public class TransactionController {
    private static final Logger logger = LoggerFactory.getLogger(TransactionController.class);

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private UserService userService;

    // ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ (добавьте в конец класса, перед закрывающей фигурной скобкой)

    // Метод для преобразования Transaction в TransactionDTO
    private TransactionDTO convertToDTO(Transaction transaction) {
        TransactionDTO dto = new TransactionDTO();
        dto.setId(transaction.getId());
        dto.setFromCardId(transaction.getFromCard() != null ? transaction.getFromCard().getId() : null);
        dto.setToCardId(transaction.getToCard() != null ? transaction.getToCard().getId() : null);
        dto.setFromCardMasked(maskCardNumber(transaction.getFromCard() != null ?
                transaction.getFromCard().getCardNumber() : null));
        dto.setToCardMasked(maskCardNumber(transaction.getToCard() != null ?
                transaction.getToCard().getCardNumber() : null));
        dto.setAmount(transaction.getAmount());
        dto.setType(transaction.getType());
        dto.setDescription(transaction.getDescription());
        dto.setTransactionDate(transaction.getTransactionDate());
        return dto;
    }

    // Метод для маскирования номера карты
    private String maskCardNumber(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) {
            return "****";
        }
        return "**** **** **** " + cardNumber.substring(cardNumber.length() - 4);
    }

    // ОБНОВЛЕННЫЕ ENDPOINT'Ы (возвращают TransactionDTO вместо Transaction)

    // USER: Получить историю своих транзакций
    @GetMapping("/my")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Page<TransactionDTO>> getMyTransactions(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "transactionDate") String sort,
            @RequestParam(defaultValue = "desc") String direction) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        logger.info("User {} fetching transaction history - page: {}, size: {}",
                user.getUsername(), page, size);

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));

        Page<Transaction> transactions = transactionService.getUserTransactions(user, pageable);

        // Преобразуем в DTO
        Page<TransactionDTO> transactionDTOs = transactions.map(this::convertToDTO);

        logger.debug("Found {} transactions for user {}", transactions.getNumberOfElements(), user.getUsername());
        return ResponseEntity.ok(transactionDTOs);
    }

    // USER: Получить историю транзакций за период
    @GetMapping("/my/period")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Page<TransactionDTO>> getMyTransactionsByPeriod(
            Authentication authentication,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        logger.info("User {} fetching transactions from {} to {}",
                user.getUsername(), startDate, endDate);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate"));
        Page<Transaction> transactions = transactionService.getUserTransactionsByPeriod(user, startDate, endDate, pageable);

        // Преобразуем в DTO
        Page<TransactionDTO> transactionDTOs = transactions.map(this::convertToDTO);

        logger.debug("Found {} transactions for period", transactions.getNumberOfElements());
        return ResponseEntity.ok(transactionDTOs);
    }

    // USER: Получить историю транзакций по конкретной карте
    @GetMapping("/card/{cardId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Page<TransactionDTO>> getCardTransactions(
            Authentication authentication,
            @PathVariable Long cardId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        logger.info("User {} fetching transactions for card ID: {}", user.getUsername(), cardId);

        // TODO: Добавить проверку что карта принадлежит пользователю

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "transactionDate"));
        Page<Transaction> transactions = transactionService.getCardTransactions(cardId, pageable);

        // Преобразуем в DTO
        Page<TransactionDTO> transactionDTOs = transactions.map(this::convertToDTO);

        logger.debug("Found {} transactions for card {}", transactions.getNumberOfElements(), cardId);
        return ResponseEntity.ok(transactionDTOs);
    }
}