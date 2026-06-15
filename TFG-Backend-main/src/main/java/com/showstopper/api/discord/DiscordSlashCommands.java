package com.showstopper.api.discord;

import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;

import java.util.List;

/** Definiciones de slash commands del bot Showstopper. */
public final class DiscordSlashCommands {

    private DiscordSlashCommands() {}

    public static List<SlashCommandData> all() {
        return List.of(
                Commands.slash("help", "Comandos disponibles del bot Showstopper"),
                Commands.slash("perfil", "Ver tu cuenta vinculada a Showstopper"),
                Commands.slash("proximas", "Ver tus próximas partidas en torneos activos"),
                Commands.slash("equipo", "Ver tu equipo y compañeros"),
                Commands.slash("desvincular", "Desvincular tu cuenta de Discord de Showstopper")
        );
    }
}
