package com.banque.security.repository;

import com.banque.security.model.RoleCatalogue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleCatalogueRepository extends JpaRepository<RoleCatalogue, Long> {
    boolean existsByCode(String code);
}
