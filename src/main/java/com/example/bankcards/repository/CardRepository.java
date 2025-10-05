package com.example.bankcards.repository;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long>, JpaSpecificationExecutor<Card> {
    Page<Card> findByUser(User user, Pageable pageable);
    List<Card> findByUserAndStatus(User user, CardStatus status);
    Optional<Card> findByCardNumber(String cardNumber);

    @Query("SELECT c FROM Card c WHERE c.user = :user AND " +
            "(LOWER(c.cardHolder) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "c.cardNumber LIKE CONCAT('%', :search, '%'))")
    Page<Card> findByUserWithSearch(@Param("user") User user,
                                    @Param("search") String search,
                                    Pageable pageable);

    List<Card> findByExpiryDateBeforeAndStatus(LocalDate date, CardStatus status);
    List<Card> findByUserAndExpiryDateBeforeAndStatus(User user, LocalDate date, CardStatus status);
    @Modifying
    @Transactional
    @Query("UPDATE Card c SET c.status = 'EXPIRED' WHERE c.expiryDate < CURRENT_DATE AND c.status = 'ACTIVE'")
    int blockAllExpiredCards();
}