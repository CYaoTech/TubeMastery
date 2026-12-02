package com.acme.TubeMastery.controller;

import com.acme.TubeMastery.dto.ApiViews.*;
import com.acme.TubeMastery.repository.*;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

/** Endpoints REST en lecture seule (GET) pour toutes les entités. Listes paginées : ?page=0&size=50 (max 200). */
public final class ReadApiControllers {

    private ReadApiControllers() {}

    private static PageRequest page(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200));
    }

    private static <T> T orNotFound(Optional<T> o, String what) {
        return o.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, what + " introuvable"));
    }

    @RestController
    @RequestMapping("/api/v1/cards")
    public static class Cards {
        private final CardRepository repo;
        public Cards(CardRepository repo) { this.repo = repo; }

        @GetMapping
        public List<CardView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(CardView::from).getContent();
        }

        @GetMapping("/{id}")
        public CardView get(@PathVariable Long id) {
            return CardView.from(orNotFound(repo.findById(id), "Carte"));
        }
    }

    @RestController
    @RequestMapping("/api/v1/categories")
    public static class Categories {
        private final CategoryRepository repo;
        public Categories(CategoryRepository repo) { this.repo = repo; }

        @GetMapping
        public List<CategoryView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(CategoryView::from).getContent();
        }

        @GetMapping("/{id}")
        public CategoryView get(@PathVariable Long id) {
            return CategoryView.from(orNotFound(repo.findById(id), "Catégorie"));
        }
    }

    @RestController
    @RequestMapping("/api/v1")
    public static class Bids {
        private final BidRepository repo;
        public Bids(BidRepository repo) { this.repo = repo; }

        @GetMapping("/bids")
        public List<BidView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(BidView::from).getContent();
        }

        @GetMapping("/bids/{id}")
        public BidView get(@PathVariable Long id) {
            return BidView.from(orNotFound(repo.findById(id), "Mise"));
        }

        @GetMapping("/auctions/{auctionId}/bids")
        public List<BidView> byAuction(@PathVariable Long auctionId) {
            return repo.findByAuctionIdOrderByAmountDesc(auctionId).stream().map(BidView::from).toList();
        }
    }

    @RestController
    @RequestMapping("/api/v1/users")
    public static class Users {
        private final UserRepository repo;
        public Users(UserRepository repo) { this.repo = repo; }

        @GetMapping
        public List<UserView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(UserView::from).getContent();
        }

        @GetMapping("/{id}")
        public UserView get(@PathVariable Long id) {
            return UserView.from(orNotFound(repo.findById(id), "Utilisateur"));
        }

        @GetMapping("/{id}/cards")
        public List<CardView> cards(@PathVariable Long id) {
            return orNotFound(repo.findById(id), "Utilisateur").getCards().stream().map(CardView::from).toList();
        }
    }

    @RestController
    @RequestMapping("/api/v1/profiles")
    public static class Profiles {
        private final UserProfileRepository repo;
        public Profiles(UserProfileRepository repo) { this.repo = repo; }

        @GetMapping
        public List<ProfileView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(ProfileView::from).getContent();
        }

        @GetMapping("/{id}")
        public ProfileView get(@PathVariable Long id) {
            return ProfileView.from(orNotFound(repo.findById(id), "Profil"));
        }
    }

    @RestController
    @RequestMapping("/api/v1/channels")
    public static class Channels {
        private final ChannelPoolRepository repo;
        public Channels(ChannelPoolRepository repo) { this.repo = repo; }

        @GetMapping
        public List<ChannelView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(ChannelView::from).getContent();
        }

        @GetMapping("/{handle}")
        public ChannelView get(@PathVariable String handle) {
            return ChannelView.from(orNotFound(repo.findById(handle), "Chaîne"));
        }
    }
}
