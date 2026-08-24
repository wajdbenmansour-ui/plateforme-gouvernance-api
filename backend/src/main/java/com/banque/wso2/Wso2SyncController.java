package com.banque.wso2;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Déclenchement manuel de la synchronisation WSO2, réservé à l'ADMIN.
 * Equivaut à appuyer sur "Rafraîchir depuis WSO2" côté interface.
 */
@RestController
@RequestMapping("/api/admin/wso2")
@RequiredArgsConstructor
public class Wso2SyncController {

    private final Wso2SyncService syncService;

    @PostMapping("/synchroniser")
    public ResponseEntity<Map<String, Object>> synchroniser() {
        int nombre = syncService.synchroniser();
        return ResponseEntity.ok(Map.of(
                "message", "Synchronisation WSO2 effectuée",
                "apisTraitees", nombre
        ));
    }
}
