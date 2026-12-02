package com.acme.TubeMastery.service;

import com.acme.TubeMastery.model.User;
import com.acme.TubeMastery.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /** Pseudos (insensibles à la casse) qui reçoivent le rôle ADMIN : propriété app.admin-usernames=alice,bob */
    private final List<String> adminUsernames;

    public CustomUserDetailsService(UserRepository userRepository,
                                    @Value("${app.admin-usernames:}") String adminUsernames) {
        this.userRepository = userRepository;
        this.adminUsernames = Arrays.stream(adminUsernames.split(","))
            .map(String::trim).filter(n -> !n.isEmpty()).map(String::toLowerCase).toList();
    }

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        User user = userRepository.findByUsernameIgnoreCase(username.trim())
            .orElseThrow(() ->
                new UsernameNotFoundException(
                    "Utilisateur introuvable"
                )
            );

        return org.springframework.security.core.userdetails.User
            .withUsername(user.getUsername())
            .password(user.getPassword())
            .roles(adminUsernames.contains(user.getUsername().toLowerCase())
                ? new String[] {"USER", "ADMIN"} : new String[] {"USER"})
            .build();
    }
}