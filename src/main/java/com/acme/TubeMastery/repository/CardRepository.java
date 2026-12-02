package com.acme.TubeMastery.repository;

import com.acme.TubeMastery.model.Card;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long> {

    Optional<Card> findByHandle(String handle);

    boolean existsByHandle(String handle);

    /** Recherche par nom ou handle (texte vide = tout) et, si categoryId > 0, par catégorie. */
    @Query("""
        select c from Card c
        where (lower(c.name) like lower(concat('%', :q, '%')) or lower(c.handle) like lower(concat('%', :q, '%')))
          and (:categoryId = 0L or exists (select 1 from c.categories k where k.id = :categoryId))
        """)
    Page<Card> search(String q, long categoryId, Pageable pageable);

    /** Retire la carte de toutes les collections avant sa suppression (table de jointure user_cards). */
    @Modifying
    @Query(value = "DELETE FROM user_cards WHERE card_id = :cardId", nativeQuery = true)
    void removeFromAllCollections(Long cardId);
}
