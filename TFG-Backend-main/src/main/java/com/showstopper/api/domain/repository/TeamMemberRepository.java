package com.showstopper.api.domain.repository;

import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TeamMemberRepository extends JpaRepository<TeamMember, Integer> {
    /**
     * Obtiene la membresía del usuario (equipo actual).
     *
     * @param user usuario
     * @return membresía si pertenece a un equipo
     */
    Optional<TeamMember> findByUser(User user);

    /**
     * Busca una membresía por equipo y usuario.
     *
     * @param teamId id del equipo
     * @param userId id del usuario
     * @return membresía si existe
     */
    Optional<TeamMember> findByTeamIdAndUserId(Integer teamId, Integer userId);

    /**
     * Lista miembros de un equipo.
     *
     * @param teamId id del equipo
     * @return lista de membresías
     */
    List<TeamMember> findByTeamId(Integer teamId);

    /**
     * Cuenta miembros de un equipo.
     *
     * @param teamId id del equipo
     * @return número de miembros
     */
    long countByTeamId(Integer teamId);
}
