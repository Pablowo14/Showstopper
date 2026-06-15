-- MySQL Workbench Forward Engineering

SET @OLD_UNIQUE_CHECKS = @@UNIQUE_CHECKS, UNIQUE_CHECKS = 0;

SET
    @OLD_FOREIGN_KEY_CHECKS = @@FOREIGN_KEY_CHECKS,
    FOREIGN_KEY_CHECKS = 0;

SET
    @OLD_SQL_MODE = @@SQL_MODE,
    SQL_MODE = 'ONLY_FULL_GROUP_BY,STRICT_TRANS_TABLES,NO_ZERO_IN_DATE,NO_ZERO_DATE,ERROR_FOR_DIVISION_BY_ZERO,NO_ENGINE_SUBSTITUTION';

-- -----------------------------------------------------
-- Schema mydb
-- -----------------------------------------------------
-- -----------------------------------------------------
-- Schema showstopper_db
-- -----------------------------------------------------

-- -----------------------------------------------------
-- Schema showstopper_db
-- -----------------------------------------------------
CREATE SCHEMA IF NOT EXISTS `showstopper_db` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE `showstopper_db`;

-- -----------------------------------------------------
-- Table `showstopper_db`.`users`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`users` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL,
    `email` VARCHAR(100) NOT NULL,
    `password_hash` VARCHAR(255) NOT NULL,
    `riot_puuid` VARCHAR(78) NULL DEFAULT NULL,
    `riot_summoner_name` VARCHAR(50) NULL DEFAULT NULL,
    `riot_region` VARCHAR(10) NULL DEFAULT 'EUW1',
    `profile_icon_id` INT NULL DEFAULT '1',
    `rank_tier` VARCHAR(50) NULL DEFAULT NULL,
    `rank_division` VARCHAR(10) NULL DEFAULT NULL,
    `arena_elo` INT NULL DEFAULT '1200',
    `solo_wins` INT NULL DEFAULT '0',
    `solo_losses` INT NULL DEFAULT '0',
    `role` ENUM('USER', 'ADMIN') NULL DEFAULT 'USER',
    `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `username` (`username` ASC) VISIBLE,
    UNIQUE INDEX `email` (`email` ASC) VISIBLE
) ENGINE = InnoDB AUTO_INCREMENT = 2 DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table `showstopper_db`.`tournaments`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`tournaments` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(100) NOT NULL,
    `description` TEXT NULL DEFAULT NULL,
    `start_date` DATETIME NOT NULL,
    `status` ENUM(
        'OPEN',
        'ONGOING',
        'COMPLETED',
        'CANCELLED'
    ) NULL DEFAULT 'OPEN',
    `participation_type` ENUM('TEAM', 'SOLO') NOT NULL DEFAULT 'TEAM',
    `format` ENUM(
        'SINGLE_ELIMINATION',
        'DOUBLE_ELIMINATION',
        'ROUND_ROBIN'
    ) NULL DEFAULT 'SINGLE_ELIMINATION',
    `max_participants` INT NULL DEFAULT '8',
    `created_by` INT NOT NULL,
    `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `created_by` (`created_by` ASC) VISIBLE,
    CONSTRAINT `tournaments_ibfk_1` FOREIGN KEY (`created_by`) REFERENCES `showstopper_db`.`users` (`id`)
) ENGINE = InnoDB AUTO_INCREMENT = 3 DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table `showstopper_db`.`teams`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`teams` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL,
    `tag` VARCHAR(5) NOT NULL,
    `captain_id` INT NOT NULL,
    `logo_url` VARCHAR(255) NULL DEFAULT NULL,
    `average_elo` INT NULL DEFAULT '1200',
    `created_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `name` (`name` ASC) VISIBLE,
    INDEX `captain_id` (`captain_id` ASC) VISIBLE,
    CONSTRAINT `teams_ibfk_1` FOREIGN KEY (`captain_id`) REFERENCES `showstopper_db`.`users` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table `showstopper_db`.`matches`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`matches` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `tournament_id` INT NOT NULL,
    `round_number` INT NOT NULL,
    `match_order` INT NOT NULL,
    `team_a_id` INT NULL DEFAULT NULL,
    `team_b_id` INT NULL DEFAULT NULL,
    `player_a_id` INT NULL DEFAULT NULL,
    `player_b_id` INT NULL DEFAULT NULL,
    `winner_team_id` INT NULL DEFAULT NULL,
    `winner_player_id` INT NULL DEFAULT NULL,
    `status` ENUM(
        'PENDING',
        'LIVE',
        'COMPLETED',
        'DISPUTED'
    ) NULL DEFAULT 'PENDING',
    `match_date` DATETIME NULL DEFAULT NULL,
    PRIMARY KEY (`id`),
    INDEX `tournament_id` (`tournament_id` ASC) VISIBLE,
    INDEX `team_a_id` (`team_a_id` ASC) VISIBLE,
    INDEX `team_b_id` (`team_b_id` ASC) VISIBLE,
    INDEX `player_a_id` (`player_a_id` ASC) VISIBLE,
    INDEX `player_b_id` (`player_b_id` ASC) VISIBLE,
    CONSTRAINT `matches_ibfk_1` FOREIGN KEY (`tournament_id`) REFERENCES `showstopper_db`.`tournaments` (`id`) ON DELETE CASCADE,
    CONSTRAINT `matches_ibfk_2` FOREIGN KEY (`team_a_id`) REFERENCES `showstopper_db`.`teams` (`id`),
    CONSTRAINT `matches_ibfk_3` FOREIGN KEY (`team_b_id`) REFERENCES `showstopper_db`.`teams` (`id`),
    CONSTRAINT `matches_ibfk_4` FOREIGN KEY (`player_a_id`) REFERENCES `showstopper_db`.`users` (`id`),
    CONSTRAINT `matches_ibfk_5` FOREIGN KEY (`player_b_id`) REFERENCES `showstopper_db`.`users` (`id`)
) ENGINE = InnoDB AUTO_INCREMENT = 2 DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table `showstopper_db`.`team_members`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`team_members` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `team_id` INT NOT NULL,
    `user_id` INT NOT NULL,
    `role` ENUM(
        'TOP',
        'JUNGLE',
        'MID',
        'ADC',
        'SUPPORT',
        'SUB'
    ) NOT NULL,
    `joined_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE INDEX `team_id` (`team_id` ASC, `user_id` ASC) VISIBLE,
    INDEX `user_id` (`user_id` ASC) VISIBLE,
    CONSTRAINT `team_members_ibfk_1` FOREIGN KEY (`team_id`) REFERENCES `showstopper_db`.`teams` (`id`) ON DELETE CASCADE,
    CONSTRAINT `team_members_ibfk_2` FOREIGN KEY (`user_id`) REFERENCES `showstopper_db`.`users` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 4 DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table `showstopper_db`.`tournament_participants`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`tournament_participants` (
    `id` INT NOT NULL AUTO_INCREMENT,
    `tournament_id` INT NOT NULL,
    `team_id` INT NULL DEFAULT NULL,
    `user_id` INT NULL DEFAULT NULL,
    `checked_in` TINYINT(1) NULL DEFAULT '0',
    `registered_at` TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    INDEX `tournament_id` (`tournament_id` ASC) VISIBLE,
    INDEX `team_id` (`team_id` ASC) VISIBLE,
    INDEX `user_id` (`user_id` ASC) VISIBLE,
    CONSTRAINT `tournament_participants_ibfk_1` FOREIGN KEY (`tournament_id`) REFERENCES `showstopper_db`.`tournaments` (`id`) ON DELETE CASCADE,
    CONSTRAINT `tournament_participants_ibfk_2` FOREIGN KEY (`team_id`) REFERENCES `showstopper_db`.`teams` (`id`) ON DELETE CASCADE,
    CONSTRAINT `tournament_participants_ibfk_3` FOREIGN KEY (`user_id`) REFERENCES `showstopper_db`.`users` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB AUTO_INCREMENT = 4 DEFAULT CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

USE `showstopper_db`;

-- -----------------------------------------------------
-- Placeholder table for view `showstopper_db`.`v_solo_ladder`
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS `showstopper_db`.`v_solo_ladder` (`id` INT);

-- -----------------------------------------------------
-- View `showstopper_db`.`v_solo_ladder`
-- -----------------------------------------------------
DROP TABLE IF EXISTS `showstopper_db`.`v_solo_ladder`;

USE `showstopper_db`;

CREATE
OR
REPLACE
    ALGORITHM = UNDEFINED DEFINER = `root` @`localhost` SQL SECURITY DEFINER VIEW `showstopper_db`.`v_solo_ladder` AS
select
    row_number() OVER (
        ORDER BY `showstopper_db`.`users`.`arena_elo` desc, `showstopper_db`.`users`.`solo_wins` desc
    ) AS `rank_position`,
    `showstopper_db`.`users`.`username` AS `username`,
    `showstopper_db`.`users`.`profile_icon_id` AS `profile_icon_id`,
    `showstopper_db`.`users`.`rank_tier` AS `rank_tier`,
    `showstopper_db`.`users`.`arena_elo` AS `arena_elo`,
    `showstopper_db`.`users`.`solo_wins` AS `solo_wins`,
    `showstopper_db`.`users`.`solo_losses` AS `solo_losses`,
    if(
        (
            (
                `showstopper_db`.`users`.`solo_wins` + `showstopper_db`.`users`.`solo_losses`
            ) > 0
        ),
        round(
            (
                (
                    `showstopper_db`.`users`.`solo_wins` / (
                        `showstopper_db`.`users`.`solo_wins` + `showstopper_db`.`users`.`solo_losses`
                    )
                ) * 100
            ),
            1
        ),
        0
    ) AS `win_rate`
from `showstopper_db`.`users`
where (
        `showstopper_db`.`users`.`role` <> 'ADMIN'
    )
order by `showstopper_db`.`users`.`arena_elo` desc;

SET SQL_MODE = @OLD_SQL_MODE;

SET FOREIGN_KEY_CHECKS = @OLD_FOREIGN_KEY_CHECKS;

SET UNIQUE_CHECKS = @OLD_UNIQUE_CHECKS;