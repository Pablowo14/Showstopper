package com.showstopper.api.discord;

import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;

import java.awt.Color;
import java.time.Instant;
import java.util.List;

/**
 * Embeds y mensajes enriquecidos para Discord.
 */
public final class DiscordEmbeds {

    private static final Color BRAND_PURPLE = new Color(0x1e1235);
    private static final Color BRAND_GOLD = new Color(0xc9ab5a);

    private DiscordEmbeds() {}

    public static MessageEmbed profileLinked(User user) {
        String summoner = blank(user.getRiotSummonerName()) ? "(sin vincular)" : user.getRiotSummonerName();
        return new EmbedBuilder()
                .setTitle("Cuenta vinculada")
                .setColor(BRAND_GOLD)
                .addField("Invocador", summoner, true)
                .addField("Email", maskEmail(user.getEmail()), true)
                .setFooter("Showstopper")
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed profileNotLinked() {
        return new EmbedBuilder()
                .setTitle("Sin vincular")
                .setColor(BRAND_PURPLE)
                .setDescription("No tienes ninguna cuenta vinculada.\nVincúlala desde la web (Discord OAuth) y vuelve a usar `/perfil`.")
                .setFooter("Showstopper")
                .build();
    }

    /** Ayuda de slash commands (bienvenida y `/help`). */
    public static MessageEmbed botHelp(String appUrl, String serverInvite) {
        StringBuilder body = new StringBuilder();
        body.append("¡Bienvenido a **Showstopper**! 🏆\n\n");
        body.append("**Comandos**\n");
        body.append("• `/help` — Esta ayuda\n");
        body.append("• `/perfil` — Tu cuenta vinculada\n");
        body.append("• `/proximas` — Próximas partidas de torneo\n");
        body.append("• `/equipo` — Tu equipo y roster\n");
        body.append("• `/desvincular` — Quitar vínculo Discord\n\n");
        body.append("**Vincular cuenta**\n");
        body.append("Hazlo desde la web o la app (Discord OAuth). Los comandos `!` antiguos ya no funcionan.\n");

        if (!blank(appUrl)) {
            body.append("\n**Web:** ").append(appUrl.replaceAll("/$", ""));
        }
        if (!blank(serverInvite)) {
            body.append("\n**Servidor:** ").append(serverInvite);
        }

        return new EmbedBuilder()
                .setTitle("Showstopper Bot")
                .setColor(BRAND_GOLD)
                .setDescription(body.toString())
                .setFooter("Showstopper")
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageEmbed upcomingMatches(List<DiscordCommandService.UpcomingMatchView> matches, String appUrl) {
        EmbedBuilder embed = new EmbedBuilder()
                .setTitle("Próximas partidas")
                .setColor(BRAND_GOLD)
                .setTimestamp(Instant.now());

        if (matches.isEmpty()) {
            embed.setDescription("No tienes partidas pendientes en torneos en curso.");
            return embed.build();
        }

        int limit = Math.min(5, matches.size());
        for (int i = 0; i < limit; i++) {
            DiscordCommandService.UpcomingMatchView m = matches.get(i);
            embed.addField(
                    m.tournamentName() + " · Ronda " + safeRound(m.round()),
                    "Rival: **" + m.rival() + "** · Match #" + m.matchId(),
                    false
            );
        }
        if (matches.size() > limit) {
            embed.setFooter("Mostrando " + limit + " de " + matches.size() + " · Showstopper");
        } else {
            embed.setFooter("Showstopper");
        }
        return embed.build();
    }

    public static MessageCreateBuilder upcomingWithBracketButton(
            List<DiscordCommandService.UpcomingMatchView> matches,
            String appUrl,
            Integer tournamentId
    ) {
        MessageCreateBuilder builder = new MessageCreateBuilder().setEmbeds(upcomingMatches(matches, appUrl));
        if (!blank(appUrl) && tournamentId != null) {
            String url = appUrl.replaceAll("/$", "") + "/tournaments/" + tournamentId;
            builder.setComponents(ActionRow.of(Button.link(url, "Ver torneo en la web")));
        }
        return builder;
    }

    public static MessageEmbed teamInfo(Team team, List<TeamMember> members) {
        EmbedBuilder embed = new EmbedBuilder()
                .setTitle("Tu equipo")
                .setColor(BRAND_GOLD)
                .addField("Nombre", safe(team.getName()), true)
                .addField("Tag", safe(team.getTag()), true)
                .setFooter("Showstopper");

        for (TeamMember m : members) {
            String summoner = m.getUser() != null ? m.getUser().getRiotSummonerName() : null;
            String pos = m.getPosition() != null ? m.getPosition().name() : "?";
            embed.addField(pos, blank(summoner) ? "(sin Riot)" : summoner, true);
        }
        return embed.build();
    }

    public static MessageEmbed matchResultFinished(Match match) {
        String tournament = match.getTournament() != null ? match.getTournament().getName() : "Torneo";
        String teamA = match.getTeamA() != null ? match.getTeamA().getName() : "—";
        String teamB = match.getTeamB() != null ? match.getTeamB().getName() : "—";
        String scoreA = match.getScoreA() != null ? String.valueOf(match.getScoreA()) : "0";
        String scoreB = match.getScoreB() != null ? String.valueOf(match.getScoreB()) : "0";
        String winner = match.getWinner() != null ? match.getWinner().getName() : "—";

        return new EmbedBuilder()
                .setTitle("Resultado registrado")
                .setColor(BRAND_GOLD)
                .setDescription("**" + teamA + "** " + scoreA + " - " + scoreB + " **" + teamB + "**")
                .addField("Torneo", tournament, true)
                .addField("Ronda", safeRound(match.getRound()), true)
                .addField("Ganador", winner, true)
                .setFooter("Showstopper · Match #" + match.getId())
                .setTimestamp(Instant.now())
                .build();
    }

    public static MessageCreateBuilder matchResultWithLink(Match match, String appUrl) {
        MessageEmbed embed = matchResultFinished(match);
        MessageCreateBuilder builder = new MessageCreateBuilder().setEmbeds(embed);
        if (!blank(appUrl) && match.getTournament() != null) {
            String url = appUrl.replaceAll("/$", "") + "/tournaments/" + match.getTournament().getId();
            builder.setComponents(ActionRow.of(Button.link(url, "Ver bracket")));
        }
        return builder;
    }

    public static String maskEmail(String email) {
        if (blank(email)) {
            return "";
        }
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + (at >= 0 ? email.substring(at) : "");
        }
        String local = email.substring(0, at);
        String domain = email.substring(at);
        return local.charAt(0) + "***" + local.charAt(local.length() - 1) + domain;
    }

    private static String safeRound(Integer round) {
        return round != null ? String.valueOf(round) : "?";
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
