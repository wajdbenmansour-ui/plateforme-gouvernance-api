package com.banque.swagger;

import com.banque.api.Api;
import com.banque.api.ApiRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gère la checklist Swagger par API et par environnement, consultée et
 * mise à jour par USER_SECURITY. Pour chaque API, une ligne par
 * environnement (DEV/TEST/HOTFIX/PROD) est créée à la demande.
 */
@Service
@RequiredArgsConstructor
public class SwaggerValidationService {

    private final SwaggerValidationRepository repository;
    private final ApiRepository apiRepository;

    /** Vue tableau complète : pour chaque API, son statut par environnement */
    public List<SwaggerValidationDto> tableauComplet() {
        List<Api> apis = apiRepository.findAll();
        return apis.stream()
                .flatMap(api -> Arrays.stream(Environnement.values())
                        .map(env -> repository.findByApiIdAndEnvironnement(api.getId(), env)
                                .orElseGet(() -> SwaggerValidation.builder()
                                        .api(api)
                                        .environnement(env)
                                        .valide(false)
                                        .build())))
                .map(SwaggerValidationDto::fromEntity)
                .collect(Collectors.toList());
    }

    public List<SwaggerValidationDto> parApi(Long apiId) {
        return repository.findByApiId(apiId).stream()
                .map(SwaggerValidationDto::fromEntity)
                .collect(Collectors.toList());
    }

    @Transactional
    public SwaggerValidationDto basculerValidation(Long apiId, Environnement environnement,
                                                    boolean valide, String commentaire, String validePar) {
        Api api = apiRepository.findById(apiId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "API introuvable"));

        SwaggerValidation validation = repository.findByApiIdAndEnvironnement(apiId, environnement)
                .orElseGet(() -> SwaggerValidation.builder().api(api).environnement(environnement).build());

        validation.setValide(valide);
        validation.setCommentaire(commentaire);
        validation.setValidePar(validePar);
        validation.setDateValidation(LocalDateTime.now());

        return SwaggerValidationDto.fromEntity(repository.save(validation));
    }
}
