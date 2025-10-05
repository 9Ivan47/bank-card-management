package com.example.bankcards.dto;

import com.example.bankcards.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class TransactionDTO {
    private Long id;
    private Long fromCardId;
    private Long toCardId;
    private String fromCardMasked;
    private String toCardMasked;
    private BigDecimal amount;
    private TransactionType type;
    private String description;
    private LocalDateTime transactionDate;

    // Конструкторы
    public TransactionDTO() {}

    public TransactionDTO(Long id, Long fromCardId, Long toCardId, String fromCardMasked,
                          String toCardMasked, BigDecimal amount, TransactionType type,
                          String description, LocalDateTime transactionDate) {
        this.id = id;
        this.fromCardId = fromCardId;
        this.toCardId = toCardId;
        this.fromCardMasked = fromCardMasked;
        this.toCardMasked = toCardMasked;
        this.amount = amount;
        this.type = type;
        this.description = description;
        this.transactionDate = transactionDate;
    }

    // Геттеры и сеттеры
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getFromCardId() { return fromCardId; }
    public void setFromCardId(Long fromCardId) { this.fromCardId = fromCardId; }

    public Long getToCardId() { return toCardId; }
    public void setToCardId(Long toCardId) { this.toCardId = toCardId; }

    public String getFromCardMasked() { return fromCardMasked; }
    public void setFromCardMasked(String fromCardMasked) { this.fromCardMasked = fromCardMasked; }

    public String getToCardMasked() { return toCardMasked; }
    public void setToCardMasked(String toCardMasked) { this.toCardMasked = toCardMasked; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public TransactionType getType() { return type; }
    public void setType(TransactionType type) { this.type = type; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getTransactionDate() { return transactionDate; }
    public void setTransactionDate(LocalDateTime transactionDate) { this.transactionDate = transactionDate; }

    @Override
    public String toString() {
        return "TransactionDTO{" +
                "id=" + id +
                ", fromCardId=" + fromCardId +
                ", toCardId=" + toCardId +
                ", fromCardMasked='" + fromCardMasked + '\'' +
                ", toCardMasked='" + toCardMasked + '\'' +
                ", amount=" + amount +
                ", type=" + type +
                ", description='" + description + '\'' +
                ", transactionDate=" + transactionDate +
                '}';
    }
}