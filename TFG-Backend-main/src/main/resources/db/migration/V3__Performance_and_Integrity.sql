-- V3__Performance_and_Integrity.sql
-- Optimización mediante índices y seguridad mediante triggers

-- Índices de búsqueda frecuente
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_riot_puuid ON users(riot_puuid);

CREATE INDEX idx_tournaments_status ON tournaments(status);
CREATE INDEX idx_tournaments_start_date ON tournaments(start_date);

CREATE INDEX idx_matches_tournament_round ON matches(tournament_id, round);
CREATE INDEX idx_matches_status ON matches(status);

-- Trigger para asegurar la integridad de los torneos (límite de equipos)
DELIMITER //
CREATE TRIGGER tr_check_max_teams
BEFORE INSERT ON tournament_participants
FOR EACH ROW
BEGIN
    DECLARE current_count INT;
    DECLARE max_allowed INT;
    
    SELECT COUNT(*) INTO current_count FROM tournament_participants WHERE tournament_id = NEW.tournament_id;
    SELECT max_teams INTO max_allowed FROM tournaments WHERE id = NEW.tournament_id;
    
    IF current_count >= max_allowed THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El torneo ya ha alcanzado el número máximo de equipos permitidos.';
    END IF;
END;
//
DELIMITER ;
