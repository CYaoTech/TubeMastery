package com.acme.TubeMastery.repository;

import com.acme.TubeMastery.model.Card;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {

    Optional<Card> findByHandle(String handle);

    boolean existsByHandle(String handle);

    /** Retire la carte de toutes les collections avant sa suppression (table de jointure user_cards). */
    @Modifying
    @Query(value = "DELETE FROM user_cards WHERE card_id = :cardId", nativeQuery = true)
    void removeFromAllCollections(Long cardId);
}
