-- =============================================================================
-- Showstopper — Datos mínimos para demo TFG (tras reset_demo_database.sql)
-- =============================================================================
-- Equipos: TFGD (4/5, hueco SUPPORT) y TFGR (5/5). El 10º jugador es el presentador en vivo.
-- Contraseña seeds: password | Admin: admin@showstopper.gg / admin123 (DataInitializer)
-- =============================================================================

USE showstopper_db;

-- -----------------------------------------------------------------------------
-- Equipo incompleto (4/5) — hueco SUPPORT para el presentador
-- -----------------------------------------------------------------------------
INSERT INTO teams (name, tag, captain_id, active)
SELECT 'Showstopper Demo', 'TFGD', u.id, 1
FROM users u
WHERE u.email = 'seed.minigallade@mts.showstopper.local'
  AND NOT EXISTS (SELECT 1 FROM teams t WHERE t.tag = 'TFGD');

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'TOP'
FROM teams t
JOIN users u ON u.email = 'seed.minigallade@mts.showstopper.local'
WHERE t.tag = 'TFGD'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'JUNGLE'
FROM teams t
JOIN users u ON u.email = 'seed.ploetz@mts.showstopper.local'
WHERE t.tag = 'TFGD'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'MID'
FROM teams t
JOIN users u ON u.email = 'seed.turan@larva.showstopper.local'
WHERE t.tag = 'TFGD'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'ADC'
FROM teams t
JOIN users u ON u.email = 'seed.archeringui@gonza.showstopper.local'
WHERE t.tag = 'TFGD'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

-- -----------------------------------------------------------------------------
-- Segundo equipo completo (5/5) — rival listo para inscribir en torneo
-- -----------------------------------------------------------------------------
INSERT INTO teams (name, tag, captain_id, active)
SELECT 'Showstopper Rivals', 'TFGR', u.id, 1
FROM users u
WHERE u.email = 'seed.ailu@moo.showstopper.local'
  AND NOT EXISTS (SELECT 1 FROM teams t WHERE t.tag = 'TFGR');

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'TOP'
FROM teams t
JOIN users u ON u.email = 'seed.ailu@moo.showstopper.local'
WHERE t.tag = 'TFGR'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'JUNGLE'
FROM teams t
JOIN users u ON u.email = 'seed.bulletsito@euw.showstopper.local'
WHERE t.tag = 'TFGR'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'MID'
FROM teams t
JOIN users u ON u.email = 'seed.dpk@4407.showstopper.local'
WHERE t.tag = 'TFGR'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'ADC'
FROM teams t
JOIN users u ON u.email = 'seed.g2almondiga@euw.showstopper.local'
WHERE t.tag = 'TFGR'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

INSERT INTO team_members (team_id, user_id, role)
SELECT t.id, u.id, 'SUPPORT'
FROM teams t
JOIN users u ON u.email = 'seed.guesas@miau.showstopper.local'
WHERE t.tag = 'TFGR'
  AND NOT EXISTS (SELECT 1 FROM team_members m WHERE m.user_id = u.id);

-- -----------------------------------------------------------------------------
-- Torneo OPEN vacío (inscripción y bracket en la demo en vivo)
-- -----------------------------------------------------------------------------
INSERT INTO tournaments (name, description, start_date, format, status, max_teams, prize_pool)
SELECT
  'Showstopper TFG — Inscripciones',
  'Torneo de demostración. Inscribe tu equipo cuando tengas 5 jugadores con Riot vinculado.',
  DATE_ADD(NOW(), INTERVAL 14 DAY),
  'SINGLE_ELIMINATION',
  'OPEN',
  8,
  '500 RP'
FROM DUAL
WHERE NOT EXISTS (
  SELECT 1 FROM tournaments WHERE name = 'Showstopper TFG — Inscripciones'
);

SELECT 'Demo SQL aplicado.' AS info;
SELECT 'Equipos:' AS seccion;
SELECT t.id, t.name, t.tag, COUNT(m.id) AS miembros
FROM teams t
LEFT JOIN team_members m ON m.team_id = t.id
GROUP BY t.id, t.name, t.tag;

SELECT 'Torneos:' AS seccion;
SELECT id, name, status, max_teams FROM tournaments;
