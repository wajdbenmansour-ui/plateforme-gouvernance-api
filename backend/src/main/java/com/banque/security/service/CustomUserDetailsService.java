package com.banque.security.service;

import com.banque.security.model.User;
import com.banque.security.model.UserStatus;
import com.banque.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * Pont entre l'entité User (table `utilisateurs`) et Spring Security.
 *
 * Le statut du compte est traduit directement dans les flags Spring
 * Security (enabled / accountNonLocked) : un utilisateur externe en
 * attente d'approbation, rejeté, désactivé ou verrouillé ne pourra donc
 * jamais obtenir de token, quel que soit son mot de passe.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + username));

        // Rôle peut être null pour une demande externe non encore approuvée
        // (le compte est de toute façon disabled tant que statut != ACTIF)
        List<GrantedAuthority> authorities = user.getRole() == null
                ? List.of()
                : Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));

        boolean enabled = user.getStatut() == UserStatus.ACTIF;
        boolean accountNonLocked = user.getStatut() != UserStatus.VERROUILLE;

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getUsername())
                .password(user.getPassword())
                .authorities(authorities)
                .disabled(!enabled)
                .accountLocked(!accountNonLocked)
                .build();
    }
}
