package com.banque.security.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class SchemaMigrationRunner implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        assouplirContrainteRoleNullable();
        migrerChecklistTaches();
    }

    private void assouplirContrainteRoleNullable() {
        try {
            jdbcTemplate.execute("ALTER TABLE utilisateurs ALTER COLUMN role DROP NOT NULL");
            log.info("Migration : utilisateurs.role autorise NULL");
        } catch (Exception e) {
            log.warn("Migration role nullable : {}", e.getMessage());
        }
    }

    private void migrerChecklistTaches() {
        try {
            // Table absente → Hibernate la créera
            Integer tableExists = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'release_update_taches'",
                    Integer.class);
            if (tableExists == null || tableExists == 0) {
                log.info("Migration checklist : table release_update_taches absente (sera créée par Hibernate)");
                return;
            }

            Integer hasTache = countCol("tache");
            Integer hasLibelle = countCol("libelle");

            if (hasTache != null && hasTache > 0 && (hasLibelle == null || hasLibelle == 0)) {
                jdbcTemplate.execute("ALTER TABLE release_update_taches RENAME COLUMN tache TO libelle");
                log.info("Migration : colonne tache → libelle");
            }

            jdbcTemplate.execute(
                    "ALTER TABLE release_update_taches ADD COLUMN IF NOT EXISTS libelle VARCHAR(500)");
            jdbcTemplate.execute(
                    "ALTER TABLE release_update_taches ADD COLUMN IF NOT EXISTS coche BOOLEAN NOT NULL DEFAULT FALSE");
            jdbcTemplate.execute(
                    "ALTER TABLE release_update_taches ADD COLUMN IF NOT EXISTS ordre INTEGER");

            // Remplir ordre si NULL (utile si on réactive @OrderColumn plus tard)
            jdbcTemplate.execute("""
                    UPDATE release_update_taches t
                    SET ordre = sub.rn
                    FROM (
                        SELECT ctid AS rid,
                               ROW_NUMBER() OVER (PARTITION BY release_update_id ORDER BY ctid) - 1 AS rn
                        FROM release_update_taches
                    ) sub
                    WHERE t.ctid = sub.rid AND t.ordre IS NULL
                    """);

            log.info("Migration checklist taches OK");
        } catch (Exception e) {
            log.warn("Migration checklist taches : {}", e.getMessage());
        }
    }

    private Integer countCol(String col) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns "
                        + "WHERE table_name = 'release_update_taches' AND column_name = ?",
                Integer.class,
                col);
    }
}
