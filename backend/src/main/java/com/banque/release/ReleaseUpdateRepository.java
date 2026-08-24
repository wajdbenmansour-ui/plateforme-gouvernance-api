package com.banque.release;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReleaseUpdateRepository extends JpaRepository<ReleaseUpdate, Long> {
    List<ReleaseUpdate> findAllByOrderByDateMiseEnProdDesc();
}
