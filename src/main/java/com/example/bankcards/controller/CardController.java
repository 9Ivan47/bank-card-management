package com.example.bankcards.controller;

import com.example.bankcards.dto.CardDTO;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.CardService;
import com.example.bankcards.service.UserService;
import com.example.bankcards.util.CardMasker;
import jakarta.validation.Valid;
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
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/cards")
@SecurityRequirement(name = "bearerAuth")
public class CardController {
    private static final Logger logger = LoggerFactory.getLogger(CardController.class);

    @Autowired
    private CardService cardService;

    @Autowired
    private UserService userService;

    @Autowired
    private CardMasker cardMasker;

    // USER: Получить все свои карты с пагинацией
    @GetMapping("/my")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Page<CardDTO>> getMyCards(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));

        Page<Card> cards = cardService.findByUser(user, pageable);
        Page<CardDTO> cardDTOs = cards.map(this::convertToDTO);

        logger.debug("Found {} cards for user {} out of {} total",
                cards.getNumberOfElements(), user.getUsername(), cards.getTotalElements());
        return ResponseEntity.ok(cardDTOs);
    }

    // USER: Поиск своих карт
    @GetMapping("/my/search")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Page<CardDTO>> searchMyCards(
            Authentication authentication,
            @RequestParam String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        Pageable pageable = PageRequest.of(page, size);
        Page<Card> cards = cardService.findByUserWithSearch(user, search, pageable);

        Page<CardDTO> cardDTOs = cards.map(this::convertToDTO);
        return ResponseEntity.ok(cardDTOs);
    }

    // USER: Расширенная фильтрация карт
    @GetMapping("/my/filter")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Page<CardDTO>> filterMyCards(
            Authentication authentication,
            @RequestParam(required = false) CardStatus status,
            @RequestParam(required = false) String cardHolder,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        User user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        logger.info("Filtering cards for user: {} - status: {}, cardHolder: {}, expiryFrom: {}, expiryTo: {}",
                user.getUsername(), status, cardHolder, expiryDateFrom, expiryDateTo);

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));

        Page<Card> cards = cardService.findByUserWithFilters(user, status, cardHolder, expiryDateFrom, expiryDateTo, pageable);
        Page<CardDTO> cardDTOs = cards.map(this::convertToDTO);

        logger.debug("Found {} filtered cards for user {}", cards.getNumberOfElements(), user.getUsername());
        return ResponseEntity.ok(cardDTOs);
    }

    // USER: Заблокировать карту
    @PutMapping("/{cardId}/block")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<CardDTO> blockCard(@PathVariable Long cardId, Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        Card card = cardService.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        // Проверка, что карта принадлежит пользователю
        if (!card.getUser().getId().equals(userPrincipal.getId())) {
            throw new RuntimeException("Access denied");
        }

        card.setStatus(CardStatus.BLOCKED);
        Card updatedCard = cardService.save(card);
        return ResponseEntity.ok(convertToDTO(updatedCard));
    }

    // USER: Разблокировать карту
    @PutMapping("/{cardId}/activate")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<CardDTO> activateCard(@PathVariable Long cardId, Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        Card card = cardService.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        // Проверка, что карта принадлежит пользователю
        if (!card.getUser().getId().equals(userPrincipal.getId())) {
            throw new RuntimeException("Access denied");
        }

        card.setStatus(CardStatus.ACTIVE);
        Card updatedCard = cardService.save(card);
        return ResponseEntity.ok(convertToDTO(updatedCard));
    }

    // ADMIN: Получить все карты с пагинацией (для администратора)
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<CardDTO>> getAllCards(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction) {

        logger.debug("Admin fetching all cards - page: {}, size: {}, sort: {}, direction: {}",
                page, size, sort, direction);

        Sort.Direction sortDirection = direction.equalsIgnoreCase("desc") ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, sort));

        Page<Card> cards = cardService.findAll(pageable);
        Page<CardDTO> cardDTOs = cards.map(this::convertToDTO);

        logger.debug("Found {} cards out of {} total", cards.getNumberOfElements(), cards.getTotalElements());
        return ResponseEntity.ok(cardDTOs);
    }

    // ADMIN: Создать карту
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CardDTO> createCard(@Valid @RequestBody Card card) {
        // Проверка срока действия
        if (card.getExpiryDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Card expiry date cannot be in the past");
        }

        Card savedCard = cardService.save(card);
        return ResponseEntity.ok(convertToDTO(savedCard));
    }

    // ADMIN: Обновить карту
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CardDTO> updateCard(@PathVariable Long id, @Valid @RequestBody Card cardDetails) {
        Card card = cardService.findById(id)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        card.setCardHolder(cardDetails.getCardHolder());
        card.setExpiryDate(cardDetails.getExpiryDate());
        card.setStatus(cardDetails.getStatus());
        card.setBalance(cardDetails.getBalance());

        Card updatedCard = cardService.save(card);
        return ResponseEntity.ok(convertToDTO(updatedCard));
    }

    // ADMIN: Удалить карту
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteCard(@PathVariable Long id) {
        cardService.deleteById(id);
        return ResponseEntity.ok().build();
    }

    // ADMIN: Проверка и блокировка просроченных карт
    @PostMapping("/check-expired")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> checkAndBlockExpiredCards() {
        logger.info("=== STARTING MANUAL EXPIRED CARDS CHECK ===");

        int blockedCount = cardService.blockAllExpiredCardsDirectly();

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Expired cards check completed");
        response.put("blockedCount", blockedCount);
        response.put("timestamp", LocalDateTime.now());

        logger.info("=== COMPLETED: {} cards blocked via direct SQL ===", blockedCount);
        return ResponseEntity.ok(response);
    }

    // Вспомогательный метод для преобразования Card в CardDTO
    private CardDTO convertToDTO(Card card) {
        CardDTO dto = new CardDTO();
        dto.setId(card.getId());
        dto.setCardNumber(cardMasker.maskCardNumber(card.getCardNumber())); // Маскируем номер
        dto.setCardHolder(card.getCardHolder());
        dto.setExpiryDate(card.getExpiryDate());
        dto.setStatus(card.getStatus());
        dto.setBalance(card.getBalance());
        dto.setUserId(card.getUser().getId());
        return dto;
    }
}