-- Jugadores reales para clasificación (ejecutar una vez en showstopper_db).
-- Contraseña de demo para todos: password
-- PUUIDs obtenidos vía Riot Account API (2026-05-23).
--
-- Tras el INSERT, refrescar icono y ranked desde Riot (backend en marcha):
--   POST http://localhost:8080/api/test-riot/refresh-seed-leaderboard

USE showstopper_db;

-- Evita duplicados si ya existía el riot_puuid
DELETE FROM users WHERE email IN (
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

INSERT INTO users (
  username, email, password_hash, riot_puuid, riot_summoner_name, riot_region,
  rank_tier, rank_division, solo_wins, solo_losses, profile_icon_id, arena_elo, role, enabled
) VALUES
(
  'ailu_moo', 'seed.ailu@moo.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'tSSUkW-sW0KfukGChzsXnmqBba7u1t7x4phezgUvVYlbqly42NLzmVFi16R-J34fLx-QGbrl--xAUQ',
  'Ailu#MOO', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'bulletsito_euw', 'seed.bulletsito@euw.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  '18nM2rqKoSCJlp__-hE3zAM1ZEo7C3cIUEme49kA8IxgQXT7PjD3ye6Paz-o4EB35N9XL1qOKLpQiQ',
  'Bulletsito#EUW', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'dpk_4407', 'seed.dpk@4407.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'T-Y4vvfwA7c29EPDuedvNf5NWmxNCy88pstZC29aCsLzGPfy5OTlNaQ4hcyfMgFTT0gghNlMPDI7tA',
  'DPk#4407', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'g2_almondiga', 'seed.g2almondiga@euw.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'uS82HiNI-xXp-xRJ4e4L_JHhT0aCUd2wHmB7NqkqA4QjnyL2VvFrxByZq8PqMbXMa36UB9cf8w7AIQ',
  'G2 Almondiga#EUW', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'guesas_miau', 'seed.guesas@miau.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'Lfys4bUD_nyKpIGsnfYr95wOJFrDrXaVkCw1ZrqAhzy8mf0RlRtBiaM6DvO21tmk3iPHxkpyQBJ9cA',
  'Guesas#MIAU', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'mts_minigallade', 'seed.minigallade@mts.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'XplwXTBRzG8Vwqo7ZYXdoqVuQZS0FXdmByVbDudHvurJ5LCY_4mPdbPD50PIAsfqLg31rGP_7_YIMg',
  'MTS MiniGallade#MTS', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'mts_ploetz', 'seed.ploetz@mts.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'l-uXnl41BHCLkMUjUKQ8qKlDhQycG_oOziugenzrZsPTezh30VjbB8dKTNAJYo74PMR-KU7Zt9WIEA',
  'MTS Plötz#MTS', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'mts_turan', 'seed.turan@larva.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'dT9XsbwPLikYtB8Etz8QZqzAc7jqnU11ohuFEeXz1ZvKht_NkNFbXp5M5Z_UKmjAynfIBxYldYo9nQ',
  'MTS Turan#LARVA', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
),
(
  'mts_archeringui', 'seed.archeringui@gonza.showstopper.local',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'iX12wgy-YzUGnWQ_3YjW8RvZyzXn3yr1CkiMYA7mDvH5Iqqf65TEI8bD6h11Z_9yar-_T_mLRAhAAQ',
  'MTS archeringui#gonza', 'EUW1', 'UNRANKED', '', 0, 0, 1, 1000, 'USER', 1
);
