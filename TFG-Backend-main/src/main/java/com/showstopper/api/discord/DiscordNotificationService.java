package com.showstopper.api.discord;

import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.utils.messages.MessageCreateData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Notificaciones proactivas por DM (partidos, resultados, avisos admin).
 */
@Service
@RequiredArgsConstructor
public class DiscordNotificationService {

    private static final Logger log = LoggerFactory.getLogger(DiscordNotificationService.class);

    private final DiscordBotLifecycle botLifecycle;
    private final TeamMemberRepository teamMemberRepository;

    @Value("${discord.app-url:}")
    private String appUrl;

    public void sendText(String discordId, String message) {
        if (discordId == null || message == null) {
            return;
        }
        JDA jda = botLifecycle.getJda();
        if (jda == null) {
            return;
        }

        jda.retrieveUserById(discordId).queue(
                user -> user.openPrivateChannel().queue(
                        channel -> channel.sendMessage(message).queue(
                                ok -> {},
                                err -> log.warn("No se pudo enviar DM a discordId={}: {}", discordId, err.getMessage())
                        ),
                        err -> log.warn("No se pudo abrir canal privado discordId={}: {}", discordId, err.getMessage())
                ),
                err -> log.warn("No se pudo recuperar usuario discordId={}: {}", discordId, err.getMessage())
        );
    }

    public void sendMessage(String discordId, MessageCreateData message) {
        if (discordId == null || message == null) {
            return;
        }
        JDA jda = botLifecycle.getJda();
        if (jda == null) {
            return;
        }

        jda.retrieveUserById(discordId).queue(
                user -> user.openPrivateChannel().queue(
                        channel -> channel.sendMessage(message).queue(
                                ok -> {},
                                err -> log.warn("No se pudo enviar DM a discordId={}: {}", discordId, err.getMessage())
                        ),
                        err -> log.warn("No se pudo abrir canal privado discordId={}: {}", discordId, err.getMessage())
                ),
                err -> log.warn("No se pudo recuperar usuario discordId={}: {}", discordId, err.getMessage())
        );
    }

    /**
     * Aviso al generar bracket o cuando un slot del bracket queda listo para jugar.
     */
    public void notifyMatchScheduled(Match match) {
        if (match == null || match.getStatus() == MatchStatus.FINISHED) {
            return;
        }
        String tournamentName = match.getTournament() != null ? match.getTournament().getName() : "Torneo";
        String round = String.valueOf(match.getRound());
        String teamAName = match.getTeamA() != null ? match.getTeamA().getName() : null;
        String teamBName = match.getTeamB() != null ? match.getTeamB().getName() : null;

        if (match.getTeamA() != null) {
            notifyTeam(match.getTeamA().getId(), tournamentName, round,
                    teamBName != null ? teamBName : "Pendiente");
        }
        if (match.getTeamB() != null) {
            notifyTeam(match.getTeamB().getId(), tournamentName, round,
                    teamAName != null ? teamAName : "Pendiente");
        }
    }

    /**
     * Aviso cuando un partido queda finalizado (reporte manual o verificación Riot).
     */
    public void notifyMatchResultFinished(Match match) {
        if (match == null || match.getStatus() != MatchStatus.FINISHED) {
            return;
        }
        MessageCreateData message = DiscordEmbeds.matchResultWithLink(match, appUrl).build();
        notifyBothTeams(match, message);
    }

    private void notifyTeam(Integer teamId, String tournamentName, String round, String rival) {
        String text = "🏆 **¡Tu partida de Showstopper está lista!**\n\n"
                + "**Torneo:** " + tournamentName + "\n"
                + "**Ronda:** " + round + "\n"
                + "**Rival:** " + rival + "\n\n"
                + "¡Mucha suerte en la Grieta! ⚔️";
        teamMemberRepository.findByTeamId(teamId).forEach(member -> {
            if (member.getUser() != null && member.getUser().getDiscordId() != null) {
                sendText(member.getUser().getDiscordId(), text);
            }
        });
    }

    private void notifyBothTeams(Match match, MessageCreateData message) {
        if (match.getTeamA() != null) {
            teamMemberRepository.findByTeamId(match.getTeamA().getId()).forEach(m -> sendIfLinked(m, message));
        }
        if (match.getTeamB() != null) {
            teamMemberRepository.findByTeamId(match.getTeamB().getId()).forEach(m -> sendIfLinked(m, message));
        }
    }

    private void sendIfLinked(TeamMember member, MessageCreateData message) {
        if (member.getUser() != null && member.getUser().getDiscordId() != null) {
            sendMessage(member.getUser().getDiscordId(), message);
        }
    }
}
