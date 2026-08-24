package com.banque.apiproduct;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Catalogue des API Products (concept WSO2 natif : regroupement de 2+
 * API natives). Vue affichée PAR DÉFAUT à tous les rôles (voir
 * SecurityConfig : /api/api-products/** -> authenticated()).
 * Aucun endpoint de création : synchronisé depuis WSO2 uniquement
 * (voir Wso2SyncService / POST /api/admin/wso2/synchroniser).
 */
@RestController
@RequestMapping("/api/api-products")
@RequiredArgsConstructor
public class ApiProductController {

    private final ApiProductService service;

    @GetMapping
    public ResponseEntity<List<ApiProductDto>> lister(@RequestParam(required = false) String nom) {
        return ResponseEntity.ok(service.lister(nom));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiProductDto> obtenir(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtenir(id));
    }
}
