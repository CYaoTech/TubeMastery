package com.acme.TubeMastery.dto;

import com.acme.TubeMastery.model.ChannelPoolEntry;

import jakarta.validation.constraints.*;

import java.util.List;

/** Corps JSON des requêtes d'écriture (POST / PUT) de l'API REST. */
public final class ApiRequests {

    private ApiRequests() {}

    public record CardRequest(
            @NotBlank(message = "Le handle est obligatoire")
            @Pattern(regexp = "[A-Za-z0-9._-]{3,30}", message = "Handle invalide (3 à 30 caractères : lettres, chiffres, . _ -)")
            String handle,
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 255) String name,
            @Size(max = 255, message = "Description trop longue (255 caractères max)") String description,
            @Size(max = 500) @Pattern(regexp = "^$|^https?://\\S+$", message = "thumbnailUrl doit commencer par http:// ou https://")
            String thumbnailUrl,
            @PositiveOrZero(message = "Le nombre d'abonnés ne peut pas être négatif") Long subscriberCount,
            List<Long> categoryIds) {}

    public record CategoryRequest(
            @NotBlank(message = "Le nom est obligatoire") @Size(max = 255) String name) {}

    public record ChannelRequest(
            @Pattern(regexp = "[A-Za-z0-9._-]{3,30}", message = "Handle invalide (3 à 30 caractères : lettres, chiffres, . _ -)")
            String handle,
            @PositiveOrZero(message = "Le nombre d'abonnés ne peut pas être négatif") Long subscriberCount,
            ChannelPoolEntry.Status status,
            @Size(max = 255) String source) {}

    /** Création d'un compte (équivalent de /auth/register). */
    public record CreateUserRequest(
            @NotBlank(message = "Le pseudo ne peut pas être vide")
            @Size(min = 3, max = 50, message = "Le pseudo doit faire entre 3 et 50 caractères") String username,
            @NotBlank(message = "L'adresse e-mail ne peut pas être vide")
            @Email(message = "L'adresse e-mail doit être valide") @Size(max = 254) String email,
            @NotBlank(message = "Le mot de passe ne peut pas être vide")
            @Size(min = 6, message = "Le mot de passe doit faire au moins 6 caractères") String password) {}

    /** Champs facultatifs : seuls ceux fournis sont modifiés. {@code tubecoin} est réservé aux admins. */
    public record UpdateUserRequest(
            @Email(message = "L'adresse e-mail doit être valide") @Size(max = 254) String email,
            @Size(min = 6, message = "Le mot de passe doit faire au moins 6 caractères") String password,
            @PositiveOrZero(message = "Les TubeCoins ne peuvent pas être négatifs") Integer tubecoin) {}

    public record ProfileRequest(
            @Size(max = 500, message = "La bio doit faire 500 caractères maximum") String bio,
            @Size(max = 255, message = "L'adresse de l'image est trop longue")
            @Pattern(regexp = "^$|^https?://\\S+$", message = "L'avatar doit être une adresse commençant par http:// ou https://")
            String avatarUrl) {}

    public record CreateBidRequest(
            @NotNull(message = "auctionId est obligatoire") Long auctionId,
            @Min(value = 1, message = "Mise invalide") int amount) {}
}
