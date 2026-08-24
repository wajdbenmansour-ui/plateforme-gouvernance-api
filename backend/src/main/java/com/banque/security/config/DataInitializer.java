package com.banque.security.config;

import com.banque.security.model.Role;
import com.banque.security.model.RoleCatalogue;
import com.banque.security.model.User;
import com.banque.security.model.UserStatus;
import com.banque.security.repository.RoleCatalogueRepository;
import com.banque.security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crée un compte ADMIN par défaut au premier démarrage si la table
 * `utilisateurs` est vide, afin de pouvoir se connecter et commencer
 * à administrer la plateforme (créer les autres comptes, approuver les
 * demandes externes, etc.)
 *
 * Actif UNIQUEMENT sous le profil Spring "dev". En production
 * (profil prod), ce bean n'est pas chargé : créer le premier admin
 * manuellement ou via un script SQL dédié.
 */
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleCatalogueRepository roleCatalogueRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initialiserCatalogueRoles();

        if (userRepository.count() > 0) {
            return;
        }

        User admin = User.builder()
                .username("admin")
                .password(passwordEncoder.encode("Admin@2026"))
                .email("admin@banque.local")
                .nom("Administrateur")
                .prenom("Système")
                .role(Role.ADMIN)
                .externe(false)
                .statut(UserStatus.ACTIF)
                .build();

        User security = User.builder()
                .username("security1")
                .password(passwordEncoder.encode("Security@2026"))
                .email("security1@banque.local")
                .nom("Trabelsi")
                .prenom("Sami")
                .role(Role.USER_SECURITY)
                .externe(false)
                .statut(UserStatus.ACTIF)
                .build();

        User ba = User.builder()
                .username("ba1")
                .password(passwordEncoder.encode("Ba@2026"))
                .email("ba1@banque.local")
                .nom("Gharbi")
                .prenom("Amira")
                .role(Role.USER_BA)
                .externe(false)
                .statut(UserStatus.ACTIF)
                .build();

        userRepository.save(admin);
        userRepository.save(security);
        userRepository.save(ba);

        System.out.println("=================================================");
        System.out.println(" Comptes par défaut créés :");
        System.out.println("  ADMIN         -> admin / Admin@2026");
        System.out.println("  USER_SECURITY -> security1 / Security@2026");
        System.out.println("  USER_BA       -> ba1 / Ba@2026");
        System.out.println(" Pensez à changer ces mots de passe après le premier login.");
        System.out.println("=================================================");
    }

    /** Alimente la table `roles` avec les rôles applicatifs déjà actifs (enum Role) au premier démarrage */
    private void initialiserCatalogueRoles() {
        if (roleCatalogueRepository.count() > 0) {
            return;
        }
        for (Role role : Role.values()) {
            roleCatalogueRepository.save(RoleCatalogue.builder()
                    .code(role.name())
                    .libelle(libelleParDefaut(role))
                    .actifAuthentification(true)
                    .build());
        }
    }

    private String libelleParDefaut(Role role) {
        return switch (role) {
            case ADMIN -> "Administrateur de la plateforme";
            case USER_SECURITY -> "Utilisateur Sécurité (revue/validation)";
            case USER_BA -> "Business Analyst";
            case EXTERNAL_MYBIAT -> "Utilisateur externe myBIAT";
            case EXTERNAL_SAP -> "Utilisateur externe SAP";
            case EXTERNAL_T24 -> "Utilisateur externe T24";
        };
    }
}
