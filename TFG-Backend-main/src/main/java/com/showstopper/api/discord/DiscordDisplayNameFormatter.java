package com.showstopper.api.discord;

import net.dv8tion.jda.api.entities.User;

import java.util.Map;

/**
 * Formatea el nombre visible de un usuario de Discord a partir de la respuesta de la API.
 */
public final class DiscordDisplayNameFormatter {

    private DiscordDisplayNameFormatter() {}

    /**
     * @param discordUser mapa de /users/@me o GET /users/{id}
     * @return nombre para mostrar (p. ej. {@code usuario#1234} o solo {@code usuario})
     */
    public static String format(Map<String, Object> discordUser) {
        if (discordUser == null) return null;
        return formatUsername(
                stringVal(discordUser.get("username")),
                stringVal(discordUser.get("discriminator"))
        );
    }

    /**
     * @param discordUser usuario de JDA
     * @return nombre para mostrar
     */
    public static String format(User discordUser) {
        if (discordUser == null) return null;
        String discriminator = discordUser.getDiscriminator();
        return formatUsername(discordUser.getName(), discriminator);
    }

    private static String formatUsername(String username, String discriminator) {
        if (username == null || username.isBlank()) return null;
        if (discriminator != null && !discriminator.isBlank() && !"0".equals(discriminator)) {
            return username + "#" + discriminator;
        }
        return username;
    }

    private static String stringVal(Object o) {
        return o == null ? null : o.toString();
    }
}
