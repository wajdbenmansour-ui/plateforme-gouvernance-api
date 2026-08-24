package com.banque.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Bascule de la colonne WAF (Web Application Firewall).
 * Placé sous /api/security/** : réservé à ADMIN et USER_SECURITY (voir
 * SecurityConfig). La lecture reste ouverte à tous via GET /api/apis
 * (ApiDto.waf), y compris USER_BA — mais seule cette route permet de
 * la modifier.
 *
 * NB : il n'existe PAS d'endpoint pour "SecurityAuth" : ce champ
 * (ApiDto.securityAuthType) est une chaîne extraite automatiquement de
 * WSO2 (api_key/oauth2/basic/token, voir Wso2Client), jamais une case à
 * cocher ni une valeur modifiable depuis la plateforme.
 */
@RestController
@RequestMapping("/api/security/apis")
@RequiredArgsConstructor
public class ApiSecurityController {

    private final ApiGovernanceService service;

    @PatchMapping("/{id}/waf")
    public ResponseEntity<ApiDto> definirWaf(@PathVariable Long id, @RequestBody ToggleRequest request) {
        return ResponseEntity.ok(service.definirWaf(id, request.isValide()));
    }
}
