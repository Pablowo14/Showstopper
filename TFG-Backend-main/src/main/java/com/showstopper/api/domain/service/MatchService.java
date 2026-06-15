package com.showstopper.api.domain.service;

import com.showstopper.api.web.dto.ReportMatchResultRequest;
import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentParticipant;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentParticipantRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.discord.DiscordNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Servicio encargado de la lógica de negocio para los partidos (matches).
 * Gestiona la generación de brackets, el reporte de resultados y la integración con Riot API y Discord.
 */
@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;
    private final TournamentRepository tournamentRepository;
    private final TournamentParticipantRepository participantRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final RankingService rankingService;
    private final RiotApiService riotApiService;
    private final DiscordNotificationService discordNotificationService;

    /**
     * Genera el cuadro (bracket) del torneo para formato de eliminación directa.
     * Calcula automáticamente los BYEs si el número de equipos no es potencia de 2.
     *
     * @param tournamentId Identificador del torneo.
     * @param seedByRanking Si es true, empareja a los mejores contra los peores según ELO.
     * @return Lista de partidos creados para la primera ronda.
     * @throws ResourceNotFoundException si el torneo no existe.
     * @throws BusinessException si el torneo no está en estado ONGOING o ya tiene bracket.
     */
    @Transactional
    public List<Match> generateBracket(Integer tournamentId, boolean seedByRanking) {
        Tournament tournament = tournamentRepository.findById(tournamentId)
                .orElseThrow(() -> new ResourceNotFoundException("Torneo no encontrado"));

        if (tournament.getStatus() == null || !tournament.getStatus().name().equals("ONGOING")) {
            throw new BusinessException("El torneo debe estar en estado ONGOING para generar el bracket");
        }

        List<TournamentParticipant> parts = participantRepository.findByTournamentId(tournamentId);
        List<Team> teams = parts.stream().map(TournamentParticipant::getTeam).collect(Collectors.toList());

        if (teams.isEmpty()) {
            throw new BusinessException("No hay equipos inscritos para generar el bracket");
        }

        List<Match> existing = matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(tournamentId);
        if (!existing.isEmpty()) {
            throw new BusinessException("El bracket ya ha sido generado para este torneo");
        }

        List<Team> slotList = new ArrayList<>(teams);
        if (seedByRanking) {
            slotList.sort((a, b) -> Integer.compare(rankingService.getTeamRankScore(b), rankingService.getTeamRankScore(a)));
        } else {
            Collections.shuffle(slotList);
        }

        int n = slotList.size();
        int slots = 1;
        while (slots < n) slots <<= 1;

        for (int i = n; i < slots; i++) slotList.add(null);

        List<Match> created = new ArrayList<>();
        int matchesFirstRound = slots / 2;
        for (int i = 0; i < matchesFirstRound; i++) {
            Team teamA = slotList.get(i);
            Team teamB = slotList.get(slots - 1 - i);

            Match m = Match.builder()
                    .tournament(tournament)
                    .round(1)
                    .position(i + 1)
                    .teamA(teamA)
                    .teamB(teamB)
                    .status(MatchStatus.PENDING)
                    .build();

            if (teamA == null && teamB != null) {
                m.setStatus(MatchStatus.FINISHED);
                m.setWinner(teamB);
            } else if (teamB == null && teamA != null) {
                m.setStatus(MatchStatus.FINISHED);
                m.setWinner(teamA);
            }

            created.add(matchRepository.save(m));
        }

        // Notificar a los jugadores si tienen Discord vinculado
        for (Match m : created) {
            discordNotificationService.notifyMatchScheduled(m);
        }

        return created;
    }

    /**
     * Obtiene todos los matches de un torneo ordenados por ronda y posición.
     *
     * @param tournamentId id del torneo
     * @return lista de matches
     */
    public List<Match> getMatchesForTournament(Integer tournamentId) {
        return matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(tournamentId);
    }

    /**
     * Registra el resultado reportado de un match. Actualiza estado, determina ganador y
     * avanza al ganador a la siguiente ronda.
     *
     * @param matchId Identificador del partido.
     * @param req Objeto con las puntuaciones de ambos equipos.
     * @return El partido actualizado.
     * @throws ResourceNotFoundException si el partido no existe.
     * @throws BusinessException si el partido ya está finalizado o hay empate.
     */
    @Transactional
    public Match reportResult(Integer matchId, ReportMatchResultRequest req) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found"));

        if (match.getStatus() == MatchStatus.FINISHED) {
            throw new BusinessException("El match ya está finalizado");
        }

        match.setScoreA(req.getScoreA());
        match.setScoreB(req.getScoreB());

        if (req.getScoreA() == null || req.getScoreB() == null) {
            match.setStatus(MatchStatus.ONGOING);
            matchRepository.save(match);
            return match;
        }

        if (req.getScoreA().equals(req.getScoreB())) {
            match.setStatus(MatchStatus.DISPUTED);
            matchRepository.save(match);
            return match;
        }

        Team winner = req.getScoreA() > req.getScoreB() ? match.getTeamA() : match.getTeamB();
        if (winner == null) {
            match.setStatus(MatchStatus.DISPUTED);
            matchRepository.save(match);
            return match;
        }

        match.setWinner(winner);
        match.setStatus(MatchStatus.FINISHED);
        matchRepository.save(match);

        advanceWinner(match);
        discordNotificationService.notifyMatchResultFinished(match);

        return match;
    }

    /**
     * Busca en la API de Riot una partida jugada recientemente entre los miembros de los
     * dos equipos del match y reporta el resultado automáticamente.
     *
     * @param matchId Identificador del partido.
     * @return El partido actualizado con el resultado detectado.
     * @throws BusinessException si no se encuentran datos suficientes o no hay partida reciente.
     */
    @Transactional
    public Match verifyWithRiot(Integer matchId) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match no encontrado"));

        if (match.getStatus() == MatchStatus.FINISHED) {
            throw new BusinessException("El match ya está finalizado");
        }
        if (match.getTeamA() == null || match.getTeamB() == null) {
            throw new BusinessException("El match no tiene los dos equipos asignados todavía");
        }

        List<String> puuidsA = teamMemberRepository.findByTeamId(match.getTeamA().getId()).stream()
                .map(TeamMember::getUser)
                .filter(u -> u.getRiotPuuid() != null && !u.getRiotPuuid().isBlank())
                .map(u -> u.getRiotPuuid())
                .collect(Collectors.toList());

        List<String> puuidsB = teamMemberRepository.findByTeamId(match.getTeamB().getId()).stream()
                .map(TeamMember::getUser)
                .filter(u -> u.getRiotPuuid() != null && !u.getRiotPuuid().isBlank())
                .map(u -> u.getRiotPuuid())
                .collect(Collectors.toList());

        if (puuidsA.isEmpty()) {
            throw new BusinessException("Los jugadores del equipo '" + match.getTeamA().getName() + "' no tienen cuenta de Riot vinculada");
        }
        if (puuidsB.isEmpty()) {
            throw new BusinessException("Los jugadores del equipo '" + match.getTeamB().getName() + "' no tienen cuenta de Riot vinculada");
        }

        Map<String, Object> riotResult = riotApiService.findTournamentMatch(puuidsA, puuidsB, 20);

        if (riotResult == null) {
            throw new BusinessException("No se encontró ninguna partida reciente entre ambos equipos. Asegúrate de haber jugado la partida personalizada.");
        }

        String winnerSide = (String) riotResult.get("winnerSide");
        ReportMatchResultRequest req = new ReportMatchResultRequest();
        if ("A".equals(winnerSide)) {
            req.setScoreA(1);
            req.setScoreB(0);
        } else {
            req.setScoreA(0);
            req.setScoreB(1);
        }

        return reportResult(matchId, req);
    }

    /**
     * Avanza al ganador de un partido a la siguiente ronda del bracket.
     * Crea el partido de la siguiente ronda si no existe o actualiza el existente.
     * 
     * @param finished El partido que acaba de finalizar.
     */
    private void advanceWinner(Match finished) {
        Integer nextRound = finished.getRound() + 1;
        Integer nextPosition = (finished.getPosition() + 1) / 2;

        Match next = matchRepository.findByTournamentIdAndRoundAndPosition(finished.getTournament().getId(), nextRound, nextPosition);

        if (next == null) {
            Match newMatch = Match.builder()
                    .tournament(finished.getTournament())
                    .round(nextRound)
                    .position(nextPosition)
                    .status(MatchStatus.PENDING)
                    .build();

            boolean isLeft = (finished.getPosition() % 2) == 1;
            if (isLeft) newMatch.setTeamA(finished.getWinner()); else newMatch.setTeamB(finished.getWinner());

            if ((isLeft && newMatch.getTeamB() == null) || (!isLeft && newMatch.getTeamA() == null)) {
                newMatch.setStatus(MatchStatus.FINISHED);
                newMatch.setWinner(finished.getWinner());
            }

            matchRepository.save(newMatch);
            discordNotificationService.notifyMatchScheduled(newMatch);
        } else {
            boolean isLeft = (finished.getPosition() % 2) == 1;
            if (isLeft) next.setTeamA(finished.getWinner()); else next.setTeamB(finished.getWinner());
            matchRepository.save(next);
            if (next.getTeamA() != null && next.getTeamB() != null) {
                discordNotificationService.notifyMatchScheduled(next);
            }
        }
    }
}
