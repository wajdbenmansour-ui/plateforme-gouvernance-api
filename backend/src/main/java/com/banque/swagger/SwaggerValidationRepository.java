package com.banque.swagger;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SwaggerValidationRepository extends JpaRepository<SwaggerValidation, Long> {
    List<SwaggerValidation> findByApiId(Long apiId);
    Optional<SwaggerValidation> findByApiIdAndEnvironnement(Long apiId, Environnement environnement);
}
