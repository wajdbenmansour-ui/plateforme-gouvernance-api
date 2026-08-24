package com.banque.swagger;

import com.banque.security.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Accessible à ADMIN et USER_SECURITY (voir SecurityConfig : /api/security/**).
 */
@RestController
@RequestMapping("/api/security/swagger")
@RequiredArgsConstructor
public class SwaggerValidationController {

    private final SwaggerValidationService service;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<List<SwaggerValidationDto>> tableauComplet() {
        return ResponseEntity.ok(service.tableauComplet());
    }

    @GetMapping("/api/{apiId}")
    public ResponseEntity<List<SwaggerValidationDto>> parApi(@PathVariable Long apiId) {
        return ResponseEntity.ok(service.parApi(apiId));
    }

    public record BasculerValidationRequest(boolean valide, String commentaire) {}

    @PutMapping("/api/{apiId}/environnement/{environnement}")
    public ResponseEntity<SwaggerValidationDto> basculer(@PathVariable Long apiId,
                                                          @PathVariable Environnement environnement,
                                                          @RequestBody BasculerValidationRequest request,
                                                          Authentication authentication) {
        return ResponseEntity.ok(service.basculerValidation(
                apiId, environnement, request.valide(), request.commentaire(), currentUserService.nomComplet(authentication)));
    }
}
