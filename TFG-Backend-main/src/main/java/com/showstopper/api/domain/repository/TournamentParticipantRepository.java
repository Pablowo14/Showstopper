package com.showstopper.api.domain.repository;

import com.showstopper.api.domain.model.TournamentParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TournamentParticipantRepository extends JpaRepository<TournamentParticipant, Integer> {
    /**
     * Comprueba si un equipo ya está inscrito en un torneo.
     *
     * @param tournamentId id del torneo
     * @param teamId id del equipo
     * @return true si existe inscripción
     */
    boolean existsByTournamentIdAndTeamId(Integer tournamentId, Integer teamId);

    /**
     * Cuenta participantes inscritos en un torneo.
     *
     * @param tournamentId id del torneo
     * @return número de participantes
     */
    long countByTournamentId(Integer tournamentId);

    /**
     * Lista participantes de un torneo.
     *
     * @param tournamentId id del torneo
     * @return lista de inscripciones
     */
    List<TournamentParticipant> findByTournamentId(Integer tournamentId);

    /**
     * Busca la inscripción de un equipo en un torneo.
     *
     * @param tournamentId id del torneo
     * @param teamId id del equipo
     * @return inscripción si existe
     */
    java.util.Optional<TournamentParticipant> findByTournamentIdAndTeamId(Integer tournamentId, Integer teamId);

    /**
     * Elimina la inscripción de un equipo en un torneo (si existe).
     *
     * @param tournamentId id del torneo
     * @param teamId id del equipo
     */
    void deleteByTournamentIdAndTeamId(Integer tournamentId, Integer teamId);
}
