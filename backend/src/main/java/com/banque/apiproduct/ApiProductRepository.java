package com.banque.apiproduct;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApiProductRepository extends JpaRepository<ApiProduct, Long> {

    Optional<ApiProduct> findByWso2Id(String wso2Id);
}
