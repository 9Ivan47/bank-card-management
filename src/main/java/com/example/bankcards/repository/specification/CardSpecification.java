package com.example.bankcards.repository.specification;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.LocalDate;

public class CardSpecification {

    public static Specification<Card> hasUser(User user) {
        return (root, query, criteriaBuilder) ->
                criteriaBuilder.equal(root.get("user"), user);
    }

    public static Specification<Card> hasStatus(CardStatus status) {
        return (root, query, criteriaBuilder) ->
                status == null ? null : criteriaBuilder.equal(root.get("status"), status);
    }

    public static Specification<Card> hasCardHolderLike(String cardHolder) {
        return (root, query, criteriaBuilder) -> {
            if (!StringUtils.hasText(cardHolder)) {
                return null;
            }
            return criteriaBuilder.like(
                    criteriaBuilder.lower(root.get("cardHolder")),
                    "%" + cardHolder.toLowerCase() + "%"
            );
        };
    }

    public static Specification<Card> expiryDateFrom(LocalDate expiryDateFrom) {
        return (root, query, criteriaBuilder) ->
                expiryDateFrom == null ? null : criteriaBuilder.greaterThanOrEqualTo(root.get("expiryDate"), expiryDateFrom);
    }

    public static Specification<Card> expiryDateTo(LocalDate expiryDateTo) {
        return (root, query, criteriaBuilder) ->
                expiryDateTo == null ? null : criteriaBuilder.lessThanOrEqualTo(root.get("expiryDate"), expiryDateTo);
    }
}