-- Indica cuándo el usuario eligió una contraseña local (registro email o "establecer contraseña").
-- NULL = solo OAuth Discord (contraseña aleatoria interna, login email no disponible).
ALTER TABLE users
    ADD COLUMN password_set_at DATETIME NULL AFTER password_hash;

-- Cuentas creadas con registro clásico o admin semilla ya tienen contraseña elegida
UPDATE users
SET password_set_at = COALESCE(created_at, NOW())
WHERE password_set_at IS NULL
  AND (discord_id IS NULL OR email NOT LIKE '%@discord.local');
