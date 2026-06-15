-- =============================================================================
-- Showstopper — Reset BD para demo TFG (conserva seeds + admin)
-- =============================================================================
-- Ejecutar en MySQL Workbench sobre showstopper_db.
-- NO borra usuarios seed (email seed.*) ni admin@showstopper.gg
-- NO ejecutar data.sql (obsoleto)
-- =============================================================================

USE showstopper_db;

-- MySQL Workbench: desactivar safe updates solo en esta sesión (DELETE sin WHERE / UPDATE con LIKE)
SET @OLD_SQL_SAFE_UPDATES = @@SQL_SAFE_UPDATES;
SET SESSION SQL_SAFE_UPDATES = 0;

SET FOREIGN_KEY_CHECKS = 0;

DELETE FROM matches;
DELETE FROM tournament_participants;
DELETE FROM tournaments;
DELETE FROM team_members;
DELETE FROM teams;

-- Usuarios de prueba antiguos; conservar admin y seeds del leaderboard
DELETE FROM users
WHERE email != 'admin@showstopper.gg'
  AND email NOT LIKE 'seed.%';

SET FOREIGN_KEY_CHECKS = 1;

-- Login email en seeds (contraseña: password)
UPDATE users
SET password_set_at = COALESCE(created_at, NOW()),
    enabled = 1
WHERE email IN (
  'seed.ailu@moo.showstopper.local',
  'seed.bulletsito@euw.showstopper.local',
  'seed.dpk@4407.showstopper.local',
  'seed.g2almondiga@euw.showstopper.local',
  'seed.guesas@miau.showstopper.local',
  'seed.minigallade@mts.showstopper.local',
  'seed.ploetz@mts.showstopper.local',
  'seed.turan@larva.showstopper.local',
  'seed.archeringui@gonza.showstopper.local'
);

SET SESSION SQL_SAFE_UPDATES = @OLD_SQL_SAFE_UPDATES;

SELECT 'Reset completado. Seeds conservados:' AS info;
SELECT id, username, email, password_set_at IS NOT NULL AS tiene_password_local
FROM users
ORDER BY role DESC, email;
