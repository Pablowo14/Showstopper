-- Nombre visible de Discord (username o username#discriminator) para el panel admin
ALTER TABLE users
    ADD COLUMN discord_username VARCHAR(64) NULL AFTER discord_id;
