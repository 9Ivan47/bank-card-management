package com.example.bankcards.controller;

import com.example.bankcards.service.CardEncryptionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/admin")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class EncryptionController {

    @Autowired
    private CardEncryptionService cardEncryptionService;

    @PostMapping("/encrypt-cards")
    public ResponseEntity<String> encryptAllCards() {
        String result = cardEncryptionService.encryptAllCards();
        return ResponseEntity.ok(result);
    }
}