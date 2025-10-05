package com.example.bankcards.controller;

import com.example.bankcards.dto.TransferRequest;
import com.example.bankcards.security.UserPrincipal;
import com.example.bankcards.service.TransferService;
import com.example.bankcards.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/transfers")
@SecurityRequirement(name = "bearerAuth")
public class TransferController {
    private static final Logger logger = LoggerFactory.getLogger(TransferController.class);

    @Autowired
    private TransferService transferService;

    @Autowired
    private UserService userService;

    @PostMapping("/between-my-cards")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<?> transferBetweenMyCards(
            @Valid @RequestBody TransferRequest transferRequest,
            Authentication authentication) {

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        logger.info("TransferController: Transfer initiated by user: {} - fromCard: {}, toCard: {}, amount: {}",
                userPrincipal.getUsername(), transferRequest.getFromCardId(),
                transferRequest.getToCardId(), transferRequest.getAmount());

        var user = userService.findById(userPrincipal.getId())
                .orElseThrow(() -> {
                    logger.error("TransferController: User not found during transfer: {}", userPrincipal.getId());
                    return new RuntimeException("User not found");
                });

        // Используем TransferService для выполнения перевода
        transferService.transferBetweenUserCards(
                user,
                transferRequest.getFromCardId(),
                transferRequest.getToCardId(),
                transferRequest.getAmount()
        );

        logger.info("TransferController: Transfer completed successfully for user: {}", user.getUsername());
        return ResponseEntity.ok("Transfer completed successfully");
    }
}