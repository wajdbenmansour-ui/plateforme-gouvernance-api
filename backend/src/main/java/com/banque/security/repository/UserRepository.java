package com.banque.security.repository;

import com.banque.security.model.Role;
import com.banque.security.model.User;
import com.banque.security.model.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux données pour l'entité User.
 * Étend JpaSpecificationExecutor pour permettre le filtrage dynamique
 * (utile pour la table de gestion des utilisateurs côté ADMIN : filtre
 * par rôle, statut, système externe, etc.)
 */
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    List<User> findByStatut(UserStatus statut);

    List<User> findByRole(Role role);

    List<User> findByExterneTrue();

    List<User> findByExterneTrueAndStatut(UserStatus statut);
}
