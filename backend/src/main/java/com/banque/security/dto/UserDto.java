package com.banque.security.dto;

import com.banque.security.model.Role;
import com.banque.security.model.User;
import com.banque.security.model.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDto {
    private Long id;
    private String username;
    private String email;
    private String nom;
    private String prenom;
    private Role role;
    private UserStatus statut;
    private boolean externe;
    private String systemeOrigine;
    private String motifDemande;
    private LocalDateTime dateCreation;
    private LocalDateTime dateApprobation;
    private String approuvePar;
    private String motifRejet;
    private LocalDateTime derniereConnexion;

    public static UserDto fromEntity(User u) {
        return UserDto.builder()
                .id(u.getId())
                .username(u.getUsername())
                .email(u.getEmail())
                .nom(u.getNom())
                .prenom(u.getPrenom())
                .role(u.getRole())
                .statut(u.getStatut())
                .externe(u.isExterne())
                .systemeOrigine(u.getSystemeOrigine())
                .motifDemande(u.getMotifDemande())
                .dateCreation(u.getDateCreation())
                .dateApprobation(u.getDateApprobation())
                .approuvePar(u.getApprouvePar())
                .motifRejet(u.getMotifRejet())
                .derniereConnexion(u.getDerniereConnexion())
                .build();
    }
}
