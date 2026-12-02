package com.acme.TubeMastery.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.acme.TubeMastery.dto.ApiRequests.CardRequest;
import com.acme.TubeMastery.model.Card;
import com.acme.TubeMastery.model.Category;
import com.acme.TubeMastery.repository.CardRepository;
import com.acme.TubeMastery.repository.CategoryRepository;
import com.acme.TubeMastery.service.CatalogService;
import com.acme.TubeMastery.service.CollectionService;

import jakarta.validation.Valid;

/**
 * Page « Catalogue » : recherche, création, modification et suppression des cartes et catégories,
 * et association des catégories aux cartes. Lecture pour tout utilisateur connecté, écriture pour les admins
 * (SecurityConfig), comme pour l'API REST.
 */
@Controller
public class CatalogController {

    private static final int PAGE_SIZE = 12;

    private final CardRepository cards;
    private final CategoryRepository categories;
    private final CatalogService catalog;
    private final CollectionService collectionService;

    public CatalogController(CardRepository cards, CategoryRepository categories,
                             CatalogService catalog, CollectionService collectionService) {
        this.cards = cards;
        this.categories = categories;
        this.catalog = catalog;
        this.collectionService = collectionService;
    }

    @GetMapping("/catalog")
    public String catalog(@RequestParam(defaultValue = "") String q,
                          @RequestParam(defaultValue = "0") long category,
                          @RequestParam(defaultValue = "0") int page,
                          @RequestParam(required = false) Long editCard,
                          @RequestParam(required = false) Long editCategory,
                          Model model, Principal principal, Authentication auth) {
        var user = collectionService.getUser(principal.getName());
        model.addAttribute("username", user.getUsername());
        model.addAttribute("tubecoin", user.getTubecoin());
        model.addAttribute("admin", auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));

        String query = q.trim();
        Page<Card> result = cards.search(query, Math.max(category, 0),
            PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("name").ascending().and(Sort.by("id"))));
        List<Category> found = query.isEmpty() ? categories.findAllByOrderByNameAsc()
            : categories.findByNameContainingIgnoreCaseOrderByNameAsc(query);

        model.addAttribute("q", query);
        model.addAttribute("categoryFilter", category);
        model.addAttribute("result", result);
        model.addAttribute("cards", result.getContent());
        model.addAttribute("categories", found);
        model.addAttribute("allCategories", categories.findAllByOrderByNameAsc());
        model.addAttribute("editCard", editCard == null ? null : cards.findById(editCard).orElse(null));
        model.addAttribute("editCategory", editCategory == null ? null : categories.findById(editCategory).orElse(null));
        return "catalog";
    }

    @PostMapping("/catalog/cards")
    public String saveCard(@RequestParam(required = false) Long id, @Valid CardRequest form,
                           BindingResult errors, RedirectAttributes ra) {
        if (errors.hasErrors()) {
            ra.addFlashAttribute("errorMessage", errors.getAllErrors().get(0).getDefaultMessage());
            return redirectEditCard(id);
        }
        try {
            Card saved = catalog.saveCard(id, form);
            ra.addFlashAttribute("successMessage", "Carte « " + saved.getName() + " » enregistrée.");
            return "redirect:/catalog?q=" + java.net.URLEncoder.encode(saved.getHandle(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
            return redirectEditCard(id);
        }
    }

    @PostMapping("/catalog/cards/{id}/delete")
    public String deleteCard(@PathVariable Long id, RedirectAttributes ra) {
        run(ra, "Carte supprimée.", () -> catalog.deleteCard(id));
        return "redirect:/catalog";
    }

    @PostMapping("/catalog/categories")
    public String saveCategory(@RequestParam(required = false) Long id, @RequestParam String name, RedirectAttributes ra) {
        run(ra, "Catégorie enregistrée.", () -> catalog.saveCategory(id, name));
        return "redirect:/catalog";
    }

    @PostMapping("/catalog/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes ra) {
        run(ra, "Catégorie supprimée.", () -> catalog.deleteCategory(id));
        return "redirect:/catalog";
    }

    private static String redirectEditCard(Long id) {
        return id == null ? "redirect:/catalog" : "redirect:/catalog?editCard=" + id;
    }

    private static void run(RedirectAttributes ra, String success, Runnable action) {
        try {
            action.run();
            ra.addFlashAttribute("successMessage", success);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("errorMessage", e.getMessage());
        }
    }
}
