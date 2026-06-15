package com.showstopper.api.domain.service;

import com.showstopper.api.web.dto.ParticipantResponse;
import com.showstopper.api.web.dto.RegisterParticipantRequest;
import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentParticipant;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.repository.TournamentParticipantRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.domain.repository.TeamRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
/**
 * Servicio de lógica de negocio para inscripciones de equipos en torneos.
 */
public class TournamentParticipantService {

    private final TournamentParticipantRepository participantRepository;
    private final TournamentRepository tournamentRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;

    /**
     * Registra un equipo en un torneo.
     *
     * @param tournamentId id del torneo donde se registra el equipo
     * @param req solicitud con el id del equipo a registrar
     * @param currentUser usuario que realiza la acción (debe ser el capitán)
     * @return respuesta con los datos de la inscripción
     */
    @Transactional
    public ParticipantResponse registerTeam(Integer tournamentId, RegisterParticipantRequest req, User currentUser) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Torneo no encontrado"));

        if (tournament.getStatus() != null && tournament.getStatus().name().equals("OPEN") == false) {
            throw new BusinessException("El torneo no está abierto para inscripciones");
        }

        Team team = teamRepository.findById(req.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("Equipo no encontrado"));

        // Solo el capitán puede inscribir al equipo
        if (team.getCaptain() == null || !team.getCaptain().getId().equals(currentUser.getId())) {
            throw new BusinessException("Solo el capitán puede inscribir al equipo");
        }

        if (participantRepository.existsByTournamentIdAndTeamId(tournamentId, team.getId())) {
            throw new BusinessException("El equipo ya está inscrito en este torneo");
        }

        // Reglas de negocio de inscripción:
        // - El equipo debe tener 5 integrantes (capitán incluido).
        // - Todos deben tener la cuenta de Riot vinculada (riotPuuid).
        //
        // Evitar iterar colecciones lazy del entity (team.getMembers()) para prevenir 500 por
        // ConcurrentModificationException durante inicialización/serialización.
        java.util.List<com.showstopper.api.domain.model.TeamMember> members = teamMemberRepository.findByTeamId(team.getId());

        // No usar Set<User>: Lombok @Data incluye relaciones en equals/hashCode y puede disparar
        // ConcurrentModificationException con colecciones lazy de Hibernate.
        java.util.Set<Integer> playerIds = new java.util.HashSet<>();
        java.util.List<User> players = new java.util.ArrayList<>();

        if (team.getCaptain() != null && team.getCaptain().getId() != null) {
            Integer id = team.getCaptain().getId();
            if (playerIds.add(id)) players.add(team.getCaptain());
        }
        for (var m : members) {
            if (m == null || m.getUser() == null || m.getUser().getId() == null) continue;
            Integer id = m.getUser().getId();
            if (playerIds.add(id)) players.add(m.getUser());
        }

        int playerCount = players.size();
        if (playerCount < 5) {
            throw new BusinessException("El equipo debe tener 5 integrantes para inscribirse en un torneo.");
        }

        boolean allLinkedToRiot = players.stream()
                .allMatch(u -> u.getRiotPuuid() != null && !u.getRiotPuuid().isBlank());
        if (!allLinkedToRiot) {
            throw new BusinessException("Todos los integrantes del equipo deben tener la cuenta de Riot vinculada para inscribirse.");
        }

        if (tournament.getMaxTeams() != null) {
            long current = participantRepository.countByTournamentId(tournamentId);
            if (current >= tournament.getMaxTeams()) {
                throw new BusinessException("El torneo ya está completo");
            }
        }

        TournamentParticipant p = TournamentParticipant.builder()
                .tournament(tournament)
                .team(team)
                .build();

        TournamentParticipant saved = participantRepository.save(p);

        return ParticipantResponse.builder()
                .id(saved.getId())
                .teamId(team.getId())
                .teamName(team.getName())
                .registeredAt(saved.getRegisteredAt())
                .build();
    }

    /**
     * Lista los participantes inscritos en un torneo.
     *
     * @param tournamentId id del torneo
     * @return lista de participantes
     */
    public List<ParticipantResponse> listParticipants(Integer tournamentId) {
        List<TournamentParticipant> list = participantRepository.findByTournamentId(tournamentId);
        return list.stream().map(p -> ParticipantResponse.builder()
                .id(p.getId())
                .teamId(p.getTeam().getId())
                .teamName(p.getTeam().getName())
                .registeredAt(p.getRegisteredAt())
                .build()).collect(Collectors.toList());
    }

    /**
     * Desinscribe un equipo del torneo (capitán o administrador puede hacerlo).
     *
     * @param tournamentId id del torneo
     * @param teamId id del equipo a desinscribir
     * @param currentUser usuario que solicita la desinscripción
     */
    @Transactional
    public void unregisterTeam(Integer tournamentId, Integer teamId, User currentUser) {
        TournamentParticipant participant = participantRepository.findByTournamentIdAndTeamId(tournamentId, teamId)
                .orElseThrow(() -> new ResourceNotFoundException("Participación no encontrada"));

        Team team = participant.getTeam();

        boolean isCaptain = team.getCaptain() != null && team.getCaptain().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() != null && currentUser.getRole().name().equals("ADMIN");

        if (!isCaptain && !isAdmin) {
            throw new com.showstopper.api.core.exception.BusinessException("No tienes permiso para desinscribir a este equipo");
        }

        participantRepository.delete(participant);
    }

    /**
     * Elimina una participación manualmente (acción de administrador).
     *
     * @param participantId id de la participación a eliminar
     */
    @Transactional
    public void adminRemoveParticipant(Integer participantId) {
        TournamentParticipant participant = participantRepository.findById(participantId)
                .orElseThrow(() -> new ResourceNotFoundException("Participación no encontrada"));
        participantRepository.delete(participant);
    }
}
