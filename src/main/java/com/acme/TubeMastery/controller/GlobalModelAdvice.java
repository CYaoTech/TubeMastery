package com.acme.TubeMastery.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.acme.TubeMastery.service.ChannelPoolService;

/** Données communes à toutes les pages (header). */
@ControllerAdvice
public class GlobalModelAdvice {

    private final ChannelPoolService poolService;

    public GlobalModelAdvice(ChannelPoolService poolService) {
        this.poolService = poolService;
    }

    /** Vrai si l'utilisateur connecté a le rôle ADMIN (affiche le lien « Catalogue » du header). */
    @ModelAttribute("admin")
    public boolean admin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /** Nombre de youtubeurs que l'on peut obtenir dans un paquet (vivier de chaînes non mortes). */
    @ModelAttribute("availableYoutubers")
    public long availableYoutubers() {
        return poolService.size();
    }
}
