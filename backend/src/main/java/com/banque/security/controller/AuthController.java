package com.banque.security.controller;

import com.banque.security.dto.ExternalRegistrationRequest;
import com.banque.security.dto.LoginRequest;
import com.banque.security.dto.LoginResponse;
import com.banque.security.dto.UserDto;
import com.banque.security.model.User;
import com.banque.security.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Endpoints publics d'authentification.
 * Aucun de ces endpoints ne requiert de token (voir SecurityConfig : /api/auth/** permitAll).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Login unique pour tous les profils : ADMIN, USER_SECURITY, USER_BA,
     * EXTERNAL_MYBIAT, EXTERNAL_SAP, EXTERNAL_T24. Le rôle renvoyé dans la réponse
     * permet au frontend de router vers le bon dashboard.
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Auto-inscription d'un utilisateur externe (myBIAT ou SAP T24).
     * Le compte créé est en attente d'approbation par un ADMIN et ne
     * pourra pas se connecter tant que la demande n'est pas validée.
     */
    @PostMapping("/external/inscription")
    public ResponseEntity<UserDto> inscriptionExterne(@Valid @RequestBody ExternalRegistrationRequest request) {
        User user = authService.inscriptionExterne(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserDto.fromEntity(user));
    }
}
