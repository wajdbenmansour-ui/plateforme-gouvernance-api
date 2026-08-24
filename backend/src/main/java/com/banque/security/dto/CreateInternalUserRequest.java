package com.banque.security.dto;

import com.banque.security.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Utilisé par un ADMIN pour créer un compte interne
 * (ADMIN, USER_SECURITY, USER_BA). Le compte est actif immédiatement.
 */
@Getter
@Setter
public class CreateInternalUserRequest {

    @NotBlank
    @Size(min = 4, max = 50)
    private String username;

    @NotBlank
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
    private String password;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String nom;

    @NotBlank
    private String prenom;

    @NotNull
    private Role role; // doit être ADMIN, USER_SECURITY ou USER_BA
}
