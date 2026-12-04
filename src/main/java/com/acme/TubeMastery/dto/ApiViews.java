package com.acme.TubeMastery.dto;

import com.acme.TubeMastery.model.*;

import java.util.List;

/** Vues JSON en lecture seule des entités (évite les cycles JPA et n'expose jamais email/mot de passe). */
public final class ApiViews {

    private ApiViews() {}

    public record CardView(Long id, String handle, String name, String description, String thumbnailUrl,
                           Long subscriberCount, String rarityCode, String rarityLabel, List<Long> categoryIds) {
        public static CardView from(Card c) {
            return new CardView(c.getId(), c.getHandle(), c.getName(), c.getDescription(), c.getThumbnailUrl(),
                c.getSubscriberCount(), c.getRarityCode(), c.getRarityLabel(),
                c.getCategories().stream().map(Category::getId).toList());
        }
    }

    public record CategoryView(Long id, String name, int cardCount) {
        public static CategoryView from(Category c) {
            return new CategoryView(c.getId(), c.getName(), c.getCards().size());
        }
    }

    public record BidView(Long id, Long auctionId, String bidder, int amount, long createdAt) {
        public static BidView from(Bid b) {
            return new BidView(b.getId(), b.getAuction().getId(), b.getBidder().getUsername(),
                b.getAmount(), b.getCreatedAt().toEpochMilli());
        }
    }

    public record UserView(Long id, String username, Integer tubecoin, int cardCount, Long profileId) {
        public static UserView from(User u) {
            return new UserView(u.getIdUser(), u.getUsername(), u.getTubecoin(), u.getCards().size(),
                u.getProfile() == null ? null : u.getProfile().getId());
        }
    }

    public record ProfileView(Long id, Long userId, String username, String bio, String avatarUrl) {
        public static ProfileView from(UserProfile p) {
            return new ProfileView(p.getId(), p.getUser().getIdUser(), p.getUser().getUsername(),
                p.getBio(), p.getAvatarUrl());
        }
    }

    /** thumbnailUrl = photo de profil YouTube (null dans les listes, pour ne pas scraper chaque chaîne). */
    public record ChannelView(String handle, Long subscriberCount, String status, String source, String thumbnailUrl) {
        public static ChannelView from(ChannelPoolEntry e) {
            return from(e, null);
        }

        public static ChannelView from(ChannelPoolEntry e, String thumbnailUrl) {
            return new ChannelView(e.getHandle(), e.getSubscriberCount(), e.getStatus().name(), e.getSource(), thumbnailUrl);
        }
    }
}
