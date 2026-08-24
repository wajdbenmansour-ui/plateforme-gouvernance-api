package com.banque.security.dto;

import com.banque.security.model.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {
    private String token;
    private String tokenType; // "Bearer"
    private Long id;
    private String username;
    private String nom;
    private String prenom;
    private String email;
    private Role role;
    private boolean externe;
    private String systemeOrigine;
    private long expiresIn; // secondes
}
