package com.banque.security.service;

import com.banque.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Résout le nom complet (prénom + nom) de l'utilisateur actuellement
 * authentifié, à partir du principal Spring Security (qui ne porte que
 * le username). Utilisé partout où une action est tracée (validation
 * Swagger, approbation d'un accès externe, revue sécurité, création
 * d'une release) : on affiche "Amira Gharbi" plutôt que "ba1" ou
 * "security1", pour rester lisible côté utilisateurs BA / Sécurité.
 */
@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepository;

    public String nomComplet(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName())
                .map(u -> u.getPrenom() + " " + u.getNom())
                .orElse(authentication.getName()); // repli sur le username si jamais introuvable
    }
}
