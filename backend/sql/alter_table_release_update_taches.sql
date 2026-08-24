-- =====================================================================
-- Checklist MEP : chaque tâche porte un état "coche" persisté en base
-- pour suivre l'avancement (rechargement de page = état conservé).
-- =====================================================================

-- Si ancienne structure (colonne unique `tache`) :
DO $$
BEGIN
  IF EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_name = 'release_update_taches' AND column_name = 'tache'
  ) AND NOT EXISTS (
    SELECT 1 FROM information_schema.columns
    WHERE table_name = 'release_update_taches' AND column_name = 'libelle'
  ) THEN
    ALTER TABLE release_update_taches RENAME TO release_update_taches_old;

    CREATE TABLE release_update_taches (
        release_update_id BIGINT NOT NULL REFERENCES release_updates(id) ON DELETE CASCADE,
        ordre              INTEGER,
        libelle            VARCHAR(500),
        coche              BOOLEAN NOT NULL DEFAULT FALSE
    );

    INSERT INTO release_update_taches (release_update_id, ordre, libelle, coche)
    SELECT release_update_id,
           ROW_NUMBER() OVER (PARTITION BY release_update_id ORDER BY tache) - 1,
           tache,
           FALSE
    FROM release_update_taches_old;

    DROP TABLE release_update_taches_old;
  END IF;
END $$;

-- Si la table existe déjà avec libelle mais sans coche :
ALTER TABLE release_update_taches ADD COLUMN IF NOT EXISTS coche BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE release_update_taches ADD COLUMN IF NOT EXISTS ordre INTEGER;
ALTER TABLE release_update_taches ADD COLUMN IF NOT EXISTS libelle VARCHAR(500);
