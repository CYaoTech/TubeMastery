package com.acme.TubeMastery.controller;

import com.acme.TubeMastery.dto.ApiRequests.*;
import com.acme.TubeMastery.dto.ApiViews.*;
import com.acme.TubeMastery.dto.RegisterRequest;
import com.acme.TubeMastery.model.*;
import com.acme.TubeMastery.repository.*;
import com.acme.TubeMastery.service.AuctionService;
import com.acme.TubeMastery.service.UserService;
import com.acme.TubeMastery.service.YoutubeServiceFinal;

import jakarta.validation.Valid;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * API REST CRUD pour toutes les entités (les enchères sont dans {@link AuctionRestController}).
 * Listes paginées : ?page=0&size=50 (max 200).
 *
 * Droits : GET pour tout utilisateur connecté ; catalogue (cartes, catégories, chaînes) et suppression
 * de mises réservés au rôle ADMIN (voir SecurityConfig) ; comptes et profils modifiables par leur
 * propriétaire (ou un admin). Les erreurs sont renvoyées en JSON {"error": "..."} (ApiExceptionHandler).
 */
public final class ApiControllers {

    private ApiControllers() {}

    private static PageRequest page(int page, int size) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200));
    }

    private static <T> T orNotFound(Optional<T> o, String what) {
        return o.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, what + " introuvable"));
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private static String emptyToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static URI location(String path, Object id) {
        return URI.create("/api/v1/" + path + "/" + id);
    }

    // ---------------------------------------------------------------- Cartes

    @RestController
    @RequestMapping("/api/v1/cards")
    public static class Cards {
        private final CardRepository repo;
        private final CategoryRepository categories;
        private final AuctionRepository auctions;

        public Cards(CardRepository repo, CategoryRepository categories, AuctionRepository auctions) {
            this.repo = repo;
            this.categories = categories;
            this.auctions = auctions;
        }

        @GetMapping
        public List<CardView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(CardView::from).getContent();
        }

        @GetMapping("/{id}")
        public CardView get(@PathVariable Long id) {
            return CardView.from(orNotFound(repo.findById(id), "Carte"));
        }

        @PostMapping
        @Transactional
        public ResponseEntity<CardView> create(@Valid @RequestBody CardRequest req) {
            if (repo.existsByHandle(req.handle())) throw conflict("Une carte existe déjà pour ce handle");
            Card card = new Card();
            apply(card, req);
            card = repo.save(card);
            return ResponseEntity.created(location("cards", card.getId())).body(CardView.from(card));
        }

        @PutMapping("/{id}")
        @Transactional
        public CardView update(@PathVariable Long id, @Valid @RequestBody CardRequest req) {
            Card card = orNotFound(repo.findById(id), "Carte");
            if (!card.getHandle().equals(req.handle()) && repo.existsByHandle(req.handle())) {
                throw conflict("Une carte existe déjà pour ce handle");
            }
            apply(card, req);
            return CardView.from(card);
        }

        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Transactional
        public void delete(@PathVariable Long id) {
            Card card = orNotFound(repo.findById(id), "Carte");
            if (auctions.existsByCard_Id(id)) throw conflict("Cette carte est liée à des enchères");
            repo.removeFromAllCollections(id);
            repo.delete(card);
        }

        private void apply(Card card, CardRequest req) {
            card.setHandle(req.handle());
            card.setName(req.name());
            card.setDescription(req.description());
            card.setThumbnailUrl(emptyToNull(req.thumbnailUrl()));
            card.setSubscriberCount(req.subscriberCount());

            List<Long> ids = req.categoryIds() == null ? List.of() : req.categoryIds().stream().distinct().toList();
            List<Category> found = categories.findAllById(ids);
            if (found.size() != ids.size()) throw badRequest("Une des catégories est introuvable");
            card.getCategories().clear();
            card.getCategories().addAll(found);
        }
    }

    // ------------------------------------------------------------ Catégories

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

        @PostMapping
        @Transactional
        public ResponseEntity<CategoryView> create(@Valid @RequestBody CategoryRequest req) {
            if (repo.findByNameIgnoreCase(req.name().trim()).isPresent()) throw conflict("Cette catégorie existe déjà");
            Category category = new Category();
            category.setName(req.name().trim());
            category = repo.save(category);
            return ResponseEntity.created(location("categories", category.getId())).body(CategoryView.from(category));
        }

        @PutMapping("/{id}")
        @Transactional
        public CategoryView update(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
            Category category = orNotFound(repo.findById(id), "Catégorie");
            Optional<Category> same = repo.findByNameIgnoreCase(req.name().trim());
            if (same.isPresent() && !same.get().getId().equals(id)) throw conflict("Cette catégorie existe déjà");
            category.setName(req.name().trim());
            return CategoryView.from(category);
        }

        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Transactional
        public void delete(@PathVariable Long id) {
            Category category = orNotFound(repo.findById(id), "Catégorie");
            // Côté inverse de la N-N : on détache la catégorie des cartes avant de la supprimer
            for (Card card : new ArrayList<>(category.getCards())) {
                card.getCategories().remove(category);
            }
            repo.delete(category);
        }
    }

    // ----------------------------------------------------------------- Mises

    @RestController
    @RequestMapping("/api/v1")
    public static class Bids {
        private final BidRepository repo;
        private final AuctionService auctionService;

        public Bids(BidRepository repo, AuctionService auctionService) {
            this.repo = repo;
            this.auctionService = auctionService;
        }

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

        /** Pose une mise (mêmes règles que POST /auctions/{id}/bids : coins débités, anti-sniping...). */
        @PostMapping("/bids")
        @Transactional
        public ResponseEntity<BidView> create(@Valid @RequestBody CreateBidRequest req, Authentication auth) {
            auctionService.bid(auth.getName(), req.auctionId(), req.amount());
            // La mise qu'on vient de poser est la plus haute de l'enchère
            Bid bid = repo.findByAuctionIdOrderByAmountDesc(req.auctionId()).get(0);
            return ResponseEntity.created(location("bids", bid.getId())).body(BidView.from(bid));
        }

        /**
         * Nettoyage de l'historique (admin). Refusé sur une enchère active : supprimer une mise
         * en cours fausserait le prix courant et les TubeCoins bloqués. Pas de PUT : une mise est immuable.
         */
        @DeleteMapping("/bids/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Transactional
        public void delete(@PathVariable Long id) {
            Bid bid = orNotFound(repo.findById(id), "Mise");
            Auction auction = bid.getAuction();
            if (auction.getStatus() == Auction.Status.ACTIVE) {
                throw conflict("Impossible de supprimer une mise d'une enchère en cours");
            }
            auction.getBids().remove(bid);
        }
    }

    // ---------------------------------------------------------- Utilisateurs

    @RestController
    @RequestMapping("/api/v1/users")
    public static class Users {
        private final UserRepository repo;
        private final UserService userService;
        private final PasswordEncoder encoder;
        private final AuctionRepository auctions;
        private final BidRepository bids;

        public Users(UserRepository repo, UserService userService, PasswordEncoder encoder,
                     AuctionRepository auctions, BidRepository bids) {
            this.repo = repo;
            this.userService = userService;
            this.encoder = encoder;
            this.auctions = auctions;
            this.bids = bids;
        }

        @GetMapping
        public List<UserView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(UserView::from).getContent();
        }

        @GetMapping("/{id}")
        public UserView get(@PathVariable Long id) {
            return UserView.from(orNotFound(repo.findById(id), "Utilisateur"));
        }

        @GetMapping("/by-name/{username}")
        public UserView getByName(@PathVariable String username) {
            return UserView.from(orNotFound(repo.findByUsernameIgnoreCase(username), "Utilisateur"));
        }

        @GetMapping("/{id}/cards")
        public List<CardView> cards(@PathVariable Long id) {
            return orNotFound(repo.findById(id), "Utilisateur").getCards().stream().map(CardView::from).toList();
        }

        /** Inscription (public, comme /auth/register) : crée aussi le profil vide. */
        @PostMapping
        public ResponseEntity<UserView> create(@Valid @RequestBody CreateUserRequest req) {
            RegisterRequest register = new RegisterRequest();
            register.setUsername(req.username());
            register.setEmail(req.email());
            register.setPassword(req.password());
            register.setConfirmPassword(req.password());
            User user;
            try {
                user = userService.registerUser(register);
            } catch (IllegalArgumentException e) {
                throw conflict(e.getMessage());
            }
            return ResponseEntity.created(location("users", user.getIdUser())).body(UserView.from(user));
        }

        /** Modifie e-mail / mot de passe (soi-même ou admin) ; les TubeCoins ne sont modifiables que par un admin. */
        @PutMapping("/{id}")
        @Transactional
        public UserView update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest req, Authentication auth) {
            User user = orNotFound(repo.findById(id), "Utilisateur");
            checkSelfOrAdmin(user, auth);

            if (req.tubecoin() != null) {
                if (!isAdmin(auth)) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seul un admin peut modifier les TubeCoins");
                }
                user.setTubecoin(req.tubecoin());
            }
            if (req.email() != null) {
                String email = req.email().trim().toLowerCase();
                if (!email.equalsIgnoreCase(user.getEmail()) && repo.existsByEmailIgnoreCase(email)) {
                    throw conflict("Cette adresse e-mail est déjà utilisée.");
                }
                user.setEmail(email);
            }
            if (req.password() != null) {
                user.setPassword(encoder.encode(req.password()));
            }
            return UserView.from(user);
        }

        /** Supprime le compte (et son profil). Refusé tant qu'il apparaît dans des enchères ou des mises. */
        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Transactional
        public void delete(@PathVariable Long id, Authentication auth) {
            User user = orNotFound(repo.findById(id), "Utilisateur");
            checkSelfOrAdmin(user, auth);
            if (auctions.existsBySeller_IdUser(id) || auctions.existsByHighestBidder_IdUser(id) || bids.existsByBidder_IdUser(id)) {
                throw conflict("Ce compte est lié à des enchères ou des mises");
            }
            repo.delete(user);
        }

        private void checkSelfOrAdmin(User user, Authentication auth) {
            if (!isAdmin(auth) && !user.getUsername().equals(auth.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce compte ne t'appartient pas");
            }
        }
    }

    // --------------------------------------------------------------- Profils

    @RestController
    @RequestMapping("/api/v1/profiles")
    public static class Profiles {
        private final UserProfileRepository repo;
        private final UserRepository users;

        public Profiles(UserProfileRepository repo, UserRepository users) {
            this.repo = repo;
            this.users = users;
        }

        @GetMapping
        public List<ProfileView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(ProfileView::from).getContent();
        }

        @GetMapping("/{id}")
        public ProfileView get(@PathVariable Long id) {
            return ProfileView.from(orNotFound(repo.findById(id), "Profil"));
        }

        /** Crée le profil de l'utilisateur connecté (un seul par joueur : 409 s'il existe déjà). */
        @PostMapping
        @Transactional
        public ResponseEntity<ProfileView> create(@Valid @RequestBody ProfileRequest req, Authentication auth) {
            User user = orNotFound(users.findByUsername(auth.getName()), "Utilisateur");
            if (user.getProfile() != null) throw conflict("Ce joueur a déjà un profil");
            UserProfile profile = new UserProfile();
            profile.setUser(user);
            profile.setBio(emptyToNull(req.bio()));
            profile.setAvatarUrl(emptyToNull(req.avatarUrl()));
            profile = repo.save(profile);
            user.setProfile(profile);
            return ResponseEntity.created(location("profiles", profile.getId())).body(ProfileView.from(profile));
        }

        @PutMapping("/{id}")
        @Transactional
        public ProfileView update(@PathVariable Long id, @Valid @RequestBody ProfileRequest req, Authentication auth) {
            UserProfile profile = orNotFound(repo.findById(id), "Profil");
            checkOwnerOrAdmin(profile, auth);
            profile.setBio(emptyToNull(req.bio()));
            profile.setAvatarUrl(emptyToNull(req.avatarUrl()));
            return ProfileView.from(profile);
        }

        @DeleteMapping("/{id}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Transactional
        public void delete(@PathVariable Long id, Authentication auth) {
            UserProfile profile = orNotFound(repo.findById(id), "Profil");
            checkOwnerOrAdmin(profile, auth);
            profile.getUser().setProfile(null);
            repo.delete(profile);
        }

        private void checkOwnerOrAdmin(UserProfile profile, Authentication auth) {
            if (!isAdmin(auth) && !profile.getUser().getUsername().equals(auth.getName())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce profil ne t'appartient pas");
            }
        }
    }

    // ---------------------------------------------------------------- Chaînes

    @RestController
    @RequestMapping("/api/v1/channels")
    public static class Channels {
        private final ChannelPoolRepository repo;
        private final CardRepository cardRepo;
        private final YoutubeServiceFinal youtube;

        public Channels(ChannelPoolRepository repo, CardRepository cardRepo, YoutubeServiceFinal youtube) {
            this.repo = repo;
            this.cardRepo = cardRepo;
            this.youtube = youtube;
        }

        @GetMapping
        public List<ChannelView> list(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
            return repo.findAll(page(page, size)).map(ChannelView::from).getContent();
        }

        @GetMapping("/{handle}")
        public ChannelView get(@PathVariable String handle) {
            ChannelPoolEntry entry = orNotFound(repo.findById(handle), "Chaîne");
            return ChannelView.from(entry, avatarOf(entry.getHandle()));
        }

        /** Photo de profil : celle de la carte si la chaîne a déjà été scrapée, sinon lue en direct sur YouTube. */
        private String avatarOf(String handle) {
            return cardRepo.findByHandle(handle.toLowerCase(Locale.ROOT))
                .map(Card::getThumbnailUrl)
                .orElseGet(() -> {
                    try {
                        return youtube.getYoutuber(handle).getThumbnailUrl();
                    } catch (IllegalStateException e) {
                        return null; // chaîne introuvable ou YouTube injoignable
                    }
                });
        }

        @PostMapping
        @Transactional
        public ResponseEntity<ChannelView> create(@Valid @RequestBody ChannelRequest req) {
            if (req.handle() == null) throw badRequest("Le handle est obligatoire");
            if (repo.existsById(req.handle())) throw conflict("Cette chaîne existe déjà");
            ChannelPoolEntry entry = new ChannelPoolEntry();
            entry.setHandle(req.handle());
            apply(entry, req);
            return ResponseEntity.created(location("channels", entry.getHandle()))
                .body(ChannelView.from(repo.save(entry)));
        }

        @PutMapping("/{handle}")
        @Transactional
        public ChannelView update(@PathVariable String handle, @Valid @RequestBody ChannelRequest req) {
            ChannelPoolEntry entry = orNotFound(repo.findById(handle), "Chaîne");
            if (req.handle() != null && !req.handle().equals(handle)) {
                throw badRequest("Le handle d'une chaîne ne peut pas changer");
            }
            apply(entry, req);
            return ChannelView.from(entry);
        }

        @DeleteMapping("/{handle}")
        @ResponseStatus(HttpStatus.NO_CONTENT)
        @Transactional
        public void delete(@PathVariable String handle) {
            repo.delete(orNotFound(repo.findById(handle), "Chaîne"));
        }

        private void apply(ChannelPoolEntry entry, ChannelRequest req) {
            entry.setSubscriberCount(req.subscriberCount());
            entry.setStatus(req.status() == null ? ChannelPoolEntry.Status.NEW : req.status());
            entry.setSource(emptyToNull(req.source()));
        }
    }
}
