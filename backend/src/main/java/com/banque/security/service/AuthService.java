package com.banque.security.service;

import com.banque.security.dto.ExternalRegistrationRequest;
import com.banque.security.dto.LoginRequest;
import com.banque.security.dto.LoginResponse;
import com.banque.security.exception.BusinessException;
import com.banque.security.model.Role;
import com.banque.security.model.User;
import com.banque.security.model.UserStatus;
import com.banque.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_TENTATIVES = 5;

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    /**
     * Authentifie un utilisateur, quel que soit son profil
     * (ADMIN, USER_SECURITY, USER_BA, EXTERNAL_MYBIAT, EXTERNAL_SAP, EXTERNAL_T24).
     *
     * Le contrôle du statut du compte (actif / en attente / rejeté / verrouillé)
     * est délégué à Spring Security via CustomUserDetailsService, qui lève
     * DisabledException ou LockedException selon le cas — ces exceptions sont
     * ensuite traduites en réponses HTTP explicites par GlobalExceptionHandler.
     */
    @Transactional
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException("Identifiant ou mot de passe incorrect", HttpStatus.UNAUTHORIZED));

        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
            );
        } catch (Exception ex) {
            enregistrerEchecConnexion(user);
            throw ex;
        }

        // succès : réinitialisation du compteur d'échecs + horodatage dernière connexion
        user.setTentativesEchouees(0);
        user.setDerniereConnexion(LocalDateTime.now());
        userRepository.save(user);

        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getUsername());

        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("role", user.getRole().name());
        extraClaims.put("externe", user.isExterne());
        extraClaims.put("userId", user.getId());
        if (user.isExterne()) {
            extraClaims.put("systemeOrigine", user.getSystemeOrigine());
        }

        String token = jwtService.generateToken(userDetails, extraClaims);

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .id(user.getId())
                .username(user.getUsername())
                .nom(user.getNom())
                .prenom(user.getPrenom())
                .email(user.getEmail())
                .role(user.getRole())
                .externe(user.isExterne())
                .systemeOrigine(user.getSystemeOrigine())
                .expiresIn(jwtService.getExpirationMs() / 1000)
                .build();
    }

    /**
     * Verrouille automatiquement le compte après MAX_TENTATIVES échecs consécutifs.
     */
    private void enregistrerEchecConnexion(User user) {
        user.setTentativesEchouees(user.getTentativesEchouees() + 1);
        if (user.getTentativesEchouees() >= MAX_TENTATIVES && user.getStatut() == UserStatus.ACTIF) {
            user.setStatut(UserStatus.VERROUILLE);
        }
        userRepository.save(user);
    }

    /**
     * Auto-inscription d'un utilisateur externe.
     * Aucun système / rôle n'est choisi par le demandeur : le compte est
     * créé sans rôle, statut EN_ATTENTE_APPROBATION. L'ADMIN affecte le
     * rôle (EXTERNAL_MYBIAT / SAP / T24) uniquement à l'approbation.
     * Le login reste bloqué tant que la demande n'est pas validée.
     */
    @Transactional
    public User inscriptionExterne(ExternalRegistrationRequest request) {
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
                .role(null) // affecté par l'ADMIN à l'approbation
                .externe(true)
                .systemeOrigine(null)
                .motifDemande(request.getMotifDemande())
                .statut(UserStatus.EN_ATTENTE_APPROBATION)
                .build();

        return userRepository.save(user);
    }
}
