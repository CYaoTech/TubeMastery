package com.acme.TubeMastery.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.acme.TubeMastery.dto.ApiRequests.CardRequest;
import com.acme.TubeMastery.model.Card;
import com.acme.TubeMastery.model.Category;
import com.acme.TubeMastery.repository.AuctionRepository;
import com.acme.TubeMastery.repository.CardRepository;
import com.acme.TubeMastery.repository.CategoryRepository;

/** CRUD des cartes et catégories pour la page web « Catalogue » (erreurs métier = IllegalArgumentException). */
@Service
public class CatalogService {

    private final CardRepository cards;
    private final CategoryRepository categories;
    private final AuctionRepository auctions;

    public CatalogService(CardRepository cards, CategoryRepository categories, AuctionRepository auctions) {
        this.cards = cards;
        this.categories = categories;
        this.auctions = auctions;
    }

    @Transactional
    public Card saveCard(Long id, CardRequest req) {
        Card card = id == null ? new Card() : cards.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Carte introuvable"));
        boolean handleChanged = id == null || !req.handle().equals(card.getHandle());
        if (handleChanged && cards.existsByHandle(req.handle())) {
            throw new IllegalArgumentException("Une carte existe déjà pour ce handle");
        }
        card.setHandle(req.handle());
        card.setName(req.name());
        card.setDescription(req.description());
        card.setThumbnailUrl(req.thumbnailUrl() == null || req.thumbnailUrl().isBlank() ? null : req.thumbnailUrl().trim());
        card.setSubscriberCount(req.subscriberCount());

        List<Long> ids = req.categoryIds() == null ? List.of() : req.categoryIds().stream().distinct().toList();
        List<Category> found = categories.findAllById(ids);
        if (found.size() != ids.size()) throw new IllegalArgumentException("Une des catégories est introuvable");
        card.getCategories().clear();
        card.getCategories().addAll(found);
        return cards.save(card);
    }

    @Transactional
    public void deleteCard(Long id) {
        Card card = cards.findById(id).orElseThrow(() -> new IllegalArgumentException("Carte introuvable"));
        if (auctions.existsByCard_Id(id)) throw new IllegalArgumentException("Cette carte est liée à des enchères");
        cards.removeFromAllCollections(id);
        cards.delete(card);
    }

    @Transactional
    public Category saveCategory(Long id, String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty() || name.length() > 255) throw new IllegalArgumentException("Nom de catégorie invalide (1 à 255 caractères)");
        Category category = id == null ? new Category() : categories.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Catégorie introuvable"));
        var same = categories.findByNameIgnoreCase(name);
        if (same.isPresent() && !same.get().getId().equals(category.getId())) {
            throw new IllegalArgumentException("Cette catégorie existe déjà");
        }
        category.setName(name);
        return categories.save(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categories.findById(id).orElseThrow(() -> new IllegalArgumentException("Catégorie introuvable"));
        for (Card card : new ArrayList<>(category.getCards())) {
            card.getCategories().remove(category);
        }
        categories.delete(category);
    }
}
