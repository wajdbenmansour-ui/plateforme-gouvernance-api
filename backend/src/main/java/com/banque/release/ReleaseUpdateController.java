package com.banque.release;

import jakarta.validation.Valid;
import com.banque.security.service.CurrentUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Réservé à l'ADMIN. Alimente la vue "Checklist MEP".
 */
@RestController
@RequestMapping("/api/admin/releases")
@RequiredArgsConstructor
public class ReleaseUpdateController {

    private final ReleaseUpdateService service;
    private final CurrentUserService currentUserService;

    @GetMapping
    public ResponseEntity<List<ReleaseUpdateDto>> lister() {
        return ResponseEntity.ok(service.listerChecklistMep());
    }

    @PostMapping
    public ResponseEntity<ReleaseUpdateDto> creer(@Valid @RequestBody CreateReleaseUpdateRequest request,
                                                   Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.creer(request, currentUserService.nomComplet(authentication)));
    }

    @PatchMapping("/{id}/statut")
    public ResponseEntity<ReleaseUpdateDto> changerStatut(@PathVariable Long id, @RequestParam ReleaseStatut statut) {
        return ResponseEntity.ok(service.changerStatut(id, statut));
    }

    /** Bascule une case de la checklist (état persisté en base) */
    @PatchMapping("/{id}/taches/{index}/coche")
    public ResponseEntity<ReleaseUpdateDto> basculerTache(@PathVariable Long id, @PathVariable int index) {
        return ResponseEntity.ok(service.basculerTache(id, index));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
