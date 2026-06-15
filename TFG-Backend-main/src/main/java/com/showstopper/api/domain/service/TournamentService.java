package com.showstopper.api.domain.service;

import com.showstopper.api.domain.service.mapper.TournamentMapper;

import com.showstopper.api.web.dto.CreateTournamentRequest;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentStatus;
import com.showstopper.api.domain.model.TournamentParticipant;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentParticipantRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import lombok.RequiredArgsConstructor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.discord.DiscordNotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio encargado de la lógica de negocio para los torneos.
 * Gestiona la creación, consulta y actualización de estados de los torneos.
 */
@Service
@RequiredArgsConstructor
public class TournamentService {

    private final TournamentRepository tournamentRepository;
    private final TournamentMapper tournamentMapper;
    private final MatchRepository matchRepository;
    private final TournamentParticipantRepository participantRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final DiscordNotificationService discordNotificationService;

    /**
     * Crea un nuevo torneo a partir de una petición.
     *
     * @param request datos para crear el torneo
     * @param currentUser usuario que solicita la creación
     * @return el torneo creado
     */
    @Transactional
    public Tournament createTournament(CreateTournamentRequest request, User currentUser) {
        // Aquí podrías validar si el usuario es ADMIN,
        // pero de momento asumiremos que la seguridad se gestiona en el Controller o
        // SecurityConfig.

        Tournament tournament = tournamentMapper.toEntity(request);
        tournament.setStatus(TournamentStatus.DRAFT);

        return tournamentRepository.save(tournament);
    }

    /**
     * Recupera todos los torneos registrados.
     *
     * @return lista de torneos
     */
    public List<Tournament> getAllTournaments() {
        return tournamentRepository.findAll();
    }

    /**
     * Recupera un torneo por su identificador.
     *
     * @param id id del torneo
     * @return el torneo correspondiente
     * @throws ResourceNotFoundException si el torneo no existe
     */
    public Tournament getTournamentById(Integer id) {
        return tournamentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Torneo no encontrado con ID: " + id));
    }

    /**
     * Actualiza el estado de un torneo específico.
     *
     * @param id Identificador del torneo.
     * @param newStatus Nuevo estado a aplicar.
     * @return El torneo actualizado.
     * @throws ResourceNotFoundException si el torneo no existe.
     */
    @Transactional
    public Tournament updateStatus(Integer id, TournamentStatus newStatus) {
        Tournament t = tournamentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Torneo no encontrado con ID: " + id));
        t.setStatus(newStatus);
        Tournament saved = tournamentRepository.save(t);

        if (newStatus == TournamentStatus.FINISHED) {
            long unfinished = matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(id).stream()
                    .filter(m -> m.getStatus() != MatchStatus.FINISHED)
                    .count();
            if (unfinished > 0) {
                notifyFinishedWithUnfinishedMatches(saved, unfinished);
            }
        }

        return saved;
    }

    /**
     * Notifica por Discord a los participantes cuando un torneo se marca como FINISHED pero quedan
     * partidos sin finalizar.
     *
     * @param t torneo finalizado
     * @param unfinishedCount número de partidos no finalizados
     */
    private void notifyFinishedWithUnfinishedMatches(Tournament t, long unfinishedCount) {
        // Notify all participants that have Discord linked.
        List<TournamentParticipant> participants = participantRepository.findByTournamentId(t.getId());
        Set<String> discordIds = new HashSet<>();

        for (TournamentParticipant p : participants) {
            if (p == null || p.getTeam() == null || p.getTeam().getId() == null) continue;
            Integer teamId = p.getTeam().getId();

            // captain
            if (p.getTeam().getCaptain() != null && p.getTeam().getCaptain().getDiscordId() != null) {
                discordIds.add(p.getTeam().getCaptain().getDiscordId());
            }

            for (TeamMember m : teamMemberRepository.findByTeamId(teamId)) {
                if (m == null || m.getUser() == null) continue;
                String discordId = m.getUser().getDiscordId();
                if (discordId != null && !discordId.isBlank()) discordIds.add(discordId);
            }
        }

        if (discordIds.isEmpty()) return;

        String msg =
                "⚠️ Aviso de administración\n\n" +
                "El torneo **" + t.getName() + "** se ha marcado como **Finalizado**, pero aún hay **" + unfinishedCount + "** partido(s) sin terminar.\n" +
                "Si estás jugando/pendiente, contacta con un admin o revisa el estado del bracket.";

        for (String discordId : discordIds) {
            discordNotificationService.sendText(discordId, msg);
        }
    }
}
