package com.banque.release;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReleaseUpdateService {

    private final ReleaseUpdateRepository repository;

    @Transactional(readOnly = true)
    public List<ReleaseUpdateDto> listerChecklistMep() {
        List<ReleaseUpdate> all = repository.findAllByOrderByDateMiseEnProdDesc();
        log.info("Checklist MEP : {} release(s) en base", all.size());
        return all.stream()
                .map(ReleaseUpdateDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public ReleaseUpdateDto creer(CreateReleaseUpdateRequest request, String creePar) {
        List<TacheChecklist> taches = normaliserTachesChecklist(request.getTachesChecklist());
        ReleaseUpdate release = ReleaseUpdate.builder()
                .release(request.getRelease())
                .description(request.getDescription())
                .dateMiseEnProd(request.getDateMiseEnProd())
                .statut(ReleaseStatut.PLANIFIEE)
                .creePar(creePar)
                .tachesChecklist(taches)
                .build();
        ReleaseUpdate saved = repository.save(release);
        log.info("Release créée id={} version={} taches={}", saved.getId(), saved.getRelease(), taches.size());
        return ReleaseUpdateDto.fromEntity(saved);
    }

    private List<TacheChecklist> normaliserTachesChecklist(String tachesChecklist) {
        if (tachesChecklist == null || tachesChecklist.isBlank()) {
            return new ArrayList<>();
        }
        List<String> libelles = Arrays.stream(tachesChecklist.split("[,;:\\n\\r\\-]+"))
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .collect(Collectors.toList());

        return IntStream.range(0, libelles.size())
                .mapToObj(i -> TacheChecklist.builder()
                        .libelle(libelles.get(i))
                        .coche(false)
                        .build())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    @Transactional
    public ReleaseUpdateDto changerStatut(Long id, ReleaseStatut statut) {
        ReleaseUpdate release = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Release introuvable"));
        release.setStatut(statut);
        return ReleaseUpdateDto.fromEntity(repository.save(release));
    }

    @Transactional
    public ReleaseUpdateDto basculerTache(Long releaseId, int index) {
        ReleaseUpdate release = repository.findById(releaseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Release introuvable"));

        List<TacheChecklist> taches = release.getTachesChecklist();
        if (taches == null || index < 0 || index >= taches.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Index de tâche invalide : " + index);
        }
        TacheChecklist tache = taches.get(index);
        tache.setCoche(!tache.isCoche());
        return ReleaseUpdateDto.fromEntity(repository.save(release));
    }

    @Transactional
    public void supprimer(Long id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Release introuvable");
        }
        repository.deleteById(id);
    }
}
