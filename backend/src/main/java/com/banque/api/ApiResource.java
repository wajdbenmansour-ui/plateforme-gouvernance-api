package com.banque.api;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Une "resource" WSO2 = une opération exposée par l'API : une méthode
 * HTTP (verbe) sur un chemin donné, avec sa politique de throttling.
 * Correspond au tableau "operations" renvoyé par WSO2 Publisher sur
 * GET /apis/{id} (détail complet d'une API).
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ApiResource {

    @Column(name = "methode_http", length = 10)
    private String methodeHttp; // GET, POST, PUT, DELETE, PATCH...

    @Column(name = "chemin", length = 300)
    private String chemin; // ex : /comptes/{id}/solde

    @Column(name = "politique_throttling", length = 50)
    private String politiqueThrottling; // ex : Unlimited, Gold, Silver, Bronze
}
