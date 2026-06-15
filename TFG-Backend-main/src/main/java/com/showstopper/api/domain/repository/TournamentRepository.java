package com.showstopper.api.domain.repository;

import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TournamentRepository extends JpaRepository<Tournament, Integer> {
    /**
     * Lista torneos filtrando por estado.
     *
     * @param status estado del torneo
     * @return lista de torneos
     */
    List<Tournament> findByStatus(TournamentStatus status);
}
