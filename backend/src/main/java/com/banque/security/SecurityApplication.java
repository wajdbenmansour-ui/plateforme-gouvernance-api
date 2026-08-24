package com.banque.security;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée de la plateforme de gouvernance des Integration Layers.
 *
 * Modules couverts par cette même application Spring Boot :
 *  - com.banque.security : login / JWT / RBAC / gestion des utilisateurs (internes + externes)
 *  - com.banque.wso2     : client HTTP vers l'API Publisher de WSO2 API Manager
 *  - com.banque.api      : miroir local (lecture seule) des APIs importées depuis WSO2
 *  - com.banque.release  : gestion des releases / checklist MEP (ADMIN)
 *  - com.banque.swagger  : suivi de validation des Swagger par environnement (USER_SECURITY)
 *
 * IMPORTANT : scanBasePackages="com.banque" sur @SpringBootApplication ne
 * suffit PAS à lui seul : il ne règle que le scan des @Component/@Service.
 * Par défaut, Spring Boot limite le scan des entités JPA et des
 * repositories Spring Data au package de CETTE classe (com.banque.security),
 * via le mécanisme interne @AutoConfigurationPackage — qui n'est pas
 * synchronisé avec scanBasePackages. D'où l'erreur "no bean of type
 * XxxRepository found" pour tout ce qui est dans com.banque.api,
 * com.banque.swagger, com.banque.release. @EntityScan et
 * @EnableJpaRepositories ci-dessous forcent explicitement ce scan sur
 * tout le package com.banque.
 *
 * Persistance : PostgreSQL (dev via pgAdmin, et prod) — voir application.yml.
 */
@SpringBootApplication(scanBasePackages = "com.banque")
@EntityScan(basePackages = "com.banque")
@EnableJpaRepositories(basePackages = "com.banque")
@EnableScheduling
public class SecurityApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecurityApplication.class, args);
    }
}
