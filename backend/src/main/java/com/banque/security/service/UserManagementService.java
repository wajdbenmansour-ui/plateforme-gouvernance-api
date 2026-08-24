package com.banque.security.service;

import com.banque.security.dto.ApprovalDecisionRequest;
import com.banque.security.dto.CreateInternalUserRequest;
import com.banque.security.dto.UserDto;
import com.banque.security.exception.BusinessException;
import com.banque.security.model.Role;
import com.banque.security.model.User;
import com.banque.security.model.UserStatus;
import com.banque.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Back-office de gestion des utilisateurs, réservé au rôle ADMIN.
 * Couvre :
 *  - la liste complète des utilisateurs (internes + externes) depuis la base
 *  - la création d'utilisateurs internes (ADMIN / USER_SECURITY / USER_BA)
 *  - le workflow d'approbation / rejet des utilisateurs externes
 *  - l'activation / désactivation / déverrouillage de n'importe quel compte
 */
@Service
@RequiredArgsConstructor
public class UserManagementService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UserDto> listerTousLesUtilisateurs() {
        return userRepository.findAll().stream()
                .map(UserDto::fromEntity)
                .collect(Collectors.toList());
    }

    public List<UserDto> listerUtilisateursExternesEnAttente() {
        return userRepository.findByExterneTrueAndStatut(UserStatus.EN_ATTENTE_APPROBATION).stream()
                .map(UserDto::fromEntity)
                .collect(Collectors.toList());
    }

    public List<UserDto> listerUtilisateursExternes() {
        return userRepository.findByExterneTrue().stream()
                .map(UserDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserDto creerUtilisateurInterne(CreateInternalUserRequest request) {
        if (request.getRole() == null || request.getRole().isExternal()) {
            throw new BusinessException(
                    "Ce endpoint ne permet de créer que des utilisateurs internes (ADMIN, USER_SECURITY, USER_BA)",
                    HttpStatus.BAD_REQUEST);
        }
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("Ce nom d'utilisateur est déjà utilisé", HttpStatus.CONFLICT);
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("Cet email est déjà utilisé", HttpStatus.CONFLICT);
        }

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .nom(request.getNom())
                .prenom(request.getPrenom())
                .role(request.getRole())
                .externe(false)
                .statut(UserStatus.ACTIF)
                .build();

        return UserDto.fromEntity(userRepository.save(user));
    }

    /**
     * Approuve ou rejette une demande d'accès externe (myBIAT / SAP T24).
     * Seul un utilisateur EN_ATTENTE_APPROBATION peut être traité.
     */
    @Transactional
    public UserDto traiterApprobationExterne(Long userId, ApprovalDecisionRequest decision, String traitePar) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable", HttpStatus.NOT_FOUND));

        if (!user.isExterne()) {
            throw new BusinessException("Cet utilisateur n'est pas un utilisateur externe", HttpStatus.BAD_REQUEST);
        }
        if (user.getStatut() != UserStatus.EN_ATTENTE_APPROBATION) {
            throw new BusinessException("Cette demande a déjà été traitée (statut actuel : " + user.getStatut() + ")",
                    HttpStatus.CONFLICT);
        }

        if (decision.isApprouve()) {
            // L'ADMIN DOIT affecter un rôle externe à l'approbation
            // (le demandeur n'a choisi ni système ni rôle à l'inscription)
            if (decision.getRole() == null) {
                throw new BusinessException(
                        "L'affectation d'un rôle (EXTERNAL_MYBIAT, EXTERNAL_SAP ou EXTERNAL_T24) est obligatoire pour approuver la demande",
                        HttpStatus.BAD_REQUEST);
            }
            if (!decision.getRole().isExternal()) {
                throw new BusinessException(
                        "Pour un utilisateur externe, le rôle affecté doit être un rôle externe "
                                + "(EXTERNAL_MYBIAT, EXTERNAL_SAP ou EXTERNAL_T24)",
                        HttpStatus.BAD_REQUEST);
            }
            user.setRole(decision.getRole());
            user.setSystemeOrigine(systemeDepuisRole(decision.getRole()));
            user.setStatut(UserStatus.ACTIF);
        } else {
            if (decision.getMotifRejet() == null || decision.getMotifRejet().isBlank()) {
                throw new BusinessException("Le motif de rejet est obligatoire", HttpStatus.BAD_REQUEST);
            }
            user.setStatut(UserStatus.REJETE);
            user.setMotifRejet(decision.getMotifRejet());
        }

        user.setDateApprobation(LocalDateTime.now());
        user.setApprouvePar(traitePar);

        return UserDto.fromEntity(userRepository.save(user));
    }

    /**
     * Change le rôle d'un utilisateur (réservé ADMIN).
     * Pour un compte externe, seul un rôle EXTERNAL_* est accepté.
     */
    @Transactional
    public UserDto changerRole(Long userId, Role nouveauRole) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable", HttpStatus.NOT_FOUND));

        if (user.isExterne() && !nouveauRole.isExternal()) {
            throw new BusinessException(
                    "Un utilisateur externe ne peut recevoir qu'un rôle EXTERNAL_MYBIAT, EXTERNAL_SAP ou EXTERNAL_T24",
                    HttpStatus.BAD_REQUEST);
        }
        if (!user.isExterne() && nouveauRole.isExternal()) {
            throw new BusinessException(
                    "Un utilisateur interne ne peut pas recevoir un rôle externe",
                    HttpStatus.BAD_REQUEST);
        }

        user.setRole(nouveauRole);
        if (user.isExterne()) {
            user.setSystemeOrigine(systemeDepuisRole(nouveauRole));
        }
        return UserDto.fromEntity(userRepository.save(user));
    }

    private static String systemeDepuisRole(Role role) {
        return switch (role) {
            case EXTERNAL_MYBIAT -> "MYBIAT";
            case EXTERNAL_SAP -> "SAP";
            case EXTERNAL_T24 -> "T24";
            default -> null;
        };
    }

    @Transactional
    public UserDto changerStatut(Long userId, UserStatus nouveauStatut) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("Utilisateur introuvable", HttpStatus.NOT_FOUND));

        user.setStatut(nouveauStatut);
        if (nouveauStatut == UserStatus.ACTIF) {
            user.setTentativesEchouees(0); // déverrouillage implicite
        }
        return UserDto.fromEntity(userRepository.save(user));
    }

    @Transactional
    public void supprimerUtilisateur(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new BusinessException("Utilisateur introuvable", HttpStatus.NOT_FOUND);
        }
        userRepository.deleteById(userId);
    }
}
