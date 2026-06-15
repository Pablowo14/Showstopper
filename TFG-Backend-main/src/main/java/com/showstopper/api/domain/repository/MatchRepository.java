package com.showstopper.api.domain.repository;

import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MatchRepository extends JpaRepository<Match, Integer> {
    /**
     * Lista los matches de un torneo ordenados por ronda y posición.
     *
     * @param tournamentId id del torneo
     * @return lista de matches
     */
    List<Match> findByTournamentIdOrderByRoundAscPositionAsc(Integer tournamentId);

    /**
     * Lista matches de un torneo filtrando por estado.
     *
     * @param tournamentId id del torneo
     * @param status estado del match
     * @return lista de matches
     */
    List<Match> findByTournamentIdAndStatus(Integer tournamentId, MatchStatus status);

    /**
     * Lista matches de un torneo y una ronda concreta.
     *
     * @param tournamentId id del torneo
     * @param round ronda
     * @return lista de matches
     */
    List<Match> findByTournamentIdAndRound(Integer tournamentId, Integer round);

    /**
     * Obtiene el match de un torneo por ronda y posición (slot del bracket).
     *
     * @param tournamentId id del torneo
     * @param round ronda
     * @param position posición en la ronda
     * @return match o null si no existe
     */
    Match findByTournamentIdAndRoundAndPosition(Integer tournamentId, Integer round, Integer position);
}
