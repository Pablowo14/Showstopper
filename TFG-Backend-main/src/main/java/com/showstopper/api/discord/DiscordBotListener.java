package com.showstopper.api.discord;

import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.guild.GuildJoinEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.build.SlashCommandData;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Eventos JDA: slash commands y bienvenida al servidor.
 */
@Component
@RequiredArgsConstructor
public class DiscordBotListener extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(DiscordBotListener.class);

    private final DiscordCommandService commandService;

    @Value("${discord.server-invite:}")
    private String serverInvite;

    @Value("${discord.app-url:}")
    private String appUrl;

    @Override
    public void onReady(@NotNull ReadyEvent event) {
        List<SlashCommandData> commands = DiscordSlashCommands.all();

        event.getJDA().updateCommands().addCommands(commands).queue(
                ok -> log.info("Slash commands globales registrados ({}). Pueden tardar hasta ~1h en verse en todos los servidores.",
                        commands.size()),
                err -> log.error("Error al registrar slash commands globales: {}", err.getMessage(), err)
        );

        event.getJDA().getGuilds().forEach(guild -> registerGuildSlashCommands(guild, commands));
    }

    @Override
    public void onGuildJoin(@NotNull GuildJoinEvent event) {
        registerGuildSlashCommands(event.getGuild(), DiscordSlashCommands.all());
    }

    private void registerGuildSlashCommands(Guild guild, List<SlashCommandData> commands) {
        guild.updateCommands().addCommands(commands).queue(
                ok -> log.info("Slash commands registrados en el servidor «{}» ({} comandos). Deberían verse al instante.",
                        guild.getName(), commands.size()),
                err -> log.error("Error al registrar slash commands en «{}»: {}", guild.getName(), err.getMessage(), err)
        );
    }

    @Override
    public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
        event.getUser().openPrivateChannel().queue(
                channel -> channel.sendMessageEmbeds(DiscordEmbeds.botHelp(appUrl, serverInvite)).queue(),
                err -> log.debug("No se pudo enviar DM de bienvenida a {}: {}", event.getUser().getId(), err.getMessage())
        );
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        String discordId = event.getUser().getId();
        boolean ephemeral = event.isFromGuild();

        switch (event.getName()) {
            case "help" -> event.replyEmbeds(DiscordEmbeds.botHelp(appUrl, serverInvite))
                    .setEphemeral(ephemeral)
                    .queue();
            case "perfil" -> handleProfileSlash(event, discordId, ephemeral);
            case "proximas" -> handleUpcomingSlash(event, discordId, ephemeral);
            case "equipo" -> handleTeamSlash(event, discordId, ephemeral);
            case "desvincular" -> handleUnlinkSlash(event, discordId, ephemeral);
            default -> event.reply("Comando no reconocido.").setEphemeral(ephemeral).queue();
        }
    }

    private void handleProfileSlash(SlashCommandInteractionEvent event, String discordId, boolean ephemeral) {
        Optional<User> userOpt = commandService.findLinkedUser(discordId);
        if (userOpt.isEmpty()) {
            event.replyEmbeds(DiscordEmbeds.profileNotLinked())
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        event.replyEmbeds(DiscordEmbeds.profileLinked(userOpt.get()))
                .setEphemeral(ephemeral)
                .queue();
    }

    private void handleUpcomingSlash(SlashCommandInteractionEvent event, String discordId, boolean ephemeral) {
        Optional<User> userOpt = commandService.findLinkedUser(discordId);
        if (userOpt.isEmpty()) {
            event.replyEmbeds(DiscordEmbeds.profileNotLinked())
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        Optional<TeamMember> membershipOpt = commandService.findMembership(userOpt.get());
        if (membershipOpt.isEmpty() || membershipOpt.get().getTeam() == null) {
            event.reply("No estás en ningún equipo todavía.")
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        Integer teamId = membershipOpt.get().getTeam().getId();
        List<DiscordCommandService.UpcomingMatchView> matches = commandService.findUpcomingMatches(teamId);
        Integer tournamentId = matches.isEmpty() ? null : matches.get(0).tournamentId();
        var builder = DiscordEmbeds.upcomingWithBracketButton(matches, appUrl, tournamentId);
        event.reply(builder.build())
                .setEphemeral(ephemeral)
                .queue();
    }

    private void handleTeamSlash(SlashCommandInteractionEvent event, String discordId, boolean ephemeral) {
        Optional<User> userOpt = commandService.findLinkedUser(discordId);
        if (userOpt.isEmpty()) {
            event.replyEmbeds(DiscordEmbeds.profileNotLinked())
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        Optional<TeamMember> membershipOpt = commandService.findMembership(userOpt.get());
        if (membershipOpt.isEmpty()) {
            event.reply("No estás en ningún equipo todavía.")
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        Team team = membershipOpt.get().getTeam();
        if (team == null) {
            event.reply("No se pudo cargar tu equipo.")
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        var members = commandService.listTeamMembers(team.getId());
        event.replyEmbeds(DiscordEmbeds.teamInfo(team, members))
                .setEphemeral(ephemeral)
                .queue();
    }

    private void handleUnlinkSlash(SlashCommandInteractionEvent event, String discordId, boolean ephemeral) {
        Optional<User> userOpt = commandService.findLinkedUser(discordId);
        if (userOpt.isEmpty()) {
            event.reply("No tienes ninguna cuenta vinculada.")
                    .setEphemeral(ephemeral)
                    .queue();
            return;
        }
        commandService.unlinkDiscord(discordId);
        event.reply("✅ Discord desvinculado correctamente.")
                .setEphemeral(ephemeral)
                .queue();
    }
}
