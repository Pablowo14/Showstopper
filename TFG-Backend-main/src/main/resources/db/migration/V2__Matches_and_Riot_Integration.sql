-- V2__Matches_and_Riot_Integration.sql
-- Añadimos la lógica de partidos y las columnas para la integración con Riot Games y Discord

-- Columnas de Riot y Discord en users
ALTER TABLE users ADD COLUMN riot_puuid VARCHAR(255);
ALTER TABLE users ADD COLUMN riot_summoner_name VARCHAR(100);
ALTER TABLE users ADD COLUMN riot_region VARCHAR(20);
ALTER TABLE users ADD COLUMN profile_icon_id INT;
ALTER TABLE users ADD COLUMN rank_tier VARCHAR(20);
ALTER TABLE users ADD COLUMN rank_division VARCHAR(5);
ALTER TABLE users ADD COLUMN solo_wins INT DEFAULT 0;
ALTER TABLE users ADD COLUMN solo_losses INT DEFAULT 0;
ALTER TABLE users ADD COLUMN arena_elo INT DEFAULT 1000;
ALTER TABLE users ADD COLUMN discord_id VARCHAR(50);

-- Tabla de Partidos
CREATE TABLE matches (
    id INT AUTO_INCREMENT PRIMARY KEY,
    tournament_id INT NOT NULL,
    team_a_id INT,
    team_b_id INT,
    winner_team_id INT,
    round INT NOT NULL,
    position INT NOT NULL,
    status VARCHAR(20) NOT NULL,
    score_a INT DEFAULT 0,
    score_b INT DEFAULT 0,
    riot_match_id VARCHAR(100),
    scheduled_at DATETIME,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (tournament_id) REFERENCES tournaments(id) ON DELETE CASCADE,
    FOREIGN KEY (team_a_id) REFERENCES teams(id) ON DELETE SET NULL,
    FOREIGN KEY (team_b_id) REFERENCES teams(id) ON DELETE SET NULL,
    FOREIGN KEY (winner_team_id) REFERENCES teams(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
