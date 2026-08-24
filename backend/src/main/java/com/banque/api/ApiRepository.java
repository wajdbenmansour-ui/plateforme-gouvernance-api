package com.banque.api;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ApiRepository extends JpaRepository<Api, Long>, JpaSpecificationExecutor<Api> {

    Optional<Api> findByWso2Id(String wso2Id);

    List<Api> findByStatutGouvernance(ApiStatutGouvernance statut);

    List<Api> findByTagsExternesContaining(String systeme);
}
