package com.showstopper.api.domain.service;

import com.showstopper.api.domain.service.mapper.TeamMapper;

import com.showstopper.api.web.dto.CreateTeamRequest;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.model.LanePosition;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TeamRepository;
import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
/**
 * Servicio de lógica de negocio de equipos.
 */
public class TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TeamMapper teamMapper;

    /**
     * Crea un nuevo equipo y añade al creador como capitán y miembro.
     *
     * @param request datos de creación del equipo
     * @param user usuario que crea el equipo (será el capitán)
     * @return el equipo creado
     */
    @Transactional
    public Team createTeam(CreateTeamRequest request, User user) {
        // 1. Validaciones
        if (teamMemberRepository.findByUser(user).isPresent()) {
            throw new BusinessException("Ya perteneces a un equipo.");
        }

        if (teamRepository.findActiveByName(request.getName()).isPresent()) {
            throw new BusinessException("Nombre de equipo ya existe.");
        }

        // 2. Crear el equipo usando el mapper
        Team team = teamMapper.toEntity(request);
        team.setCaptain(user);
        team.setActive(true);

        Team savedTeam = teamRepository.save(team);

        // 3. Añadir al capitán como miembro
        TeamMember member = TeamMember.builder()
                .team(savedTeam)
                .user(user)
                .position(request.getPosition())
                .build();

        teamMemberRepository.save(member);

        return savedTeam;
    }

    /**
     * Permite a un usuario unirse a un equipo en una posición específica.
     *
     * @param request contiene el id del equipo y la posición solicitada
     * @param user usuario que solicita unirse
     * @return el equipo al que se ha unido el usuario
     */
    @Transactional
    public Team joinTeam(com.showstopper.api.web.dto.JoinTeamRequest request, User user) {
        // 1. Validar que el usuario no esté en un equipo
        if (teamMemberRepository.findByUser(user).isPresent()) {
            throw new BusinessException("Ya perteneces a un equipo.");
        }

        // 2. Validar que el equipo existe
        Team team = teamRepository.findById(request.getTeamId())
                .orElseThrow(() -> new ResourceNotFoundException("El equipo no existe con ID: " + request.getTeamId()));
        if (team.getActive() != null && !team.getActive()) {
            throw new BusinessException("Este equipo está inactivo.");
        }

        // 3. Validar que la posición no esté ocupada.
        // IMPORTANTE: evitar iterar una colección JPA lazy (team.getMembers()) porque puede disparar
        // inicialización concurrente y lanzar ConcurrentModificationException en runtime.
        boolean positionTaken = teamMemberRepository.findByTeamId(team.getId()).stream()
                .anyMatch(member -> member.getPosition() == request.getPosition());

        if (positionTaken) {
            throw new BusinessException("La posición " + request.getPosition() + " ya está ocupada.");
        }

        // 4. Crear el nuevo miembro
        TeamMember newMember = TeamMember.builder()
                .team(team)
                .user(user)
                .position(request.getPosition())
                .build();

        teamMemberRepository.save(newMember);

        return team;
    }

    /**
     * Expulsa a un miembro de un equipo (acción del capitán).
     *
     * @param teamId id del equipo
     * @param targetUserId id del usuario a expulsar
     * @param currentUser usuario que realiza la expulsión (debe ser capitán)
     */
    @Transactional
    public void kickMember(Integer teamId, Integer targetUserId, User currentUser) {
        // 1. Buscar el equipo
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new ResourceNotFoundException("El equipo no existe con ID: " + teamId));

        // 2. SEGURIDAD: ¿Es el usuario actual el CAPITÁN?
        if (!team.getCaptain().getId().equals(currentUser.getId())) {
            throw new BusinessException("Solo el capitán tiene permiso para expulsar miembros.");
        }

        // 3. SEGURIDAD: ¿Está intentando auto-expulsarse?
        if (currentUser.getId().equals(targetUserId)) {
            throw new BusinessException(
                    "No puedes expulsarte a ti mismo. Usa la opción de 'Salir del equipo' o 'Disolver'.");
        }

        // 4. Buscar la membresía de la víctima
        TeamMember memberToDelete = teamMemberRepository.findByTeamIdAndUserId(teamId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("El usuario no pertenece a este equipo."));

        // 5. ¡A la calle! (Borrar registro)
        teamMemberRepository.delete(memberToDelete);
    }

    /**
     * Busca equipos por nombre o tag, con paginación.
     *
     * @param q texto de búsqueda (puede ser null/vacío)
     * @param pageable parámetros de paginación/orden
     * @return página de equipos
     */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<Team> searchTeams(String q, org.springframework.data.domain.Pageable pageable) {
        return teamRepository.search(q, pageable);
    }

    /**
     * Actualiza la posición del usuario en su equipo actual.
     *
     * @param newPosition nueva posición a asignar
     * @param user usuario autenticado
     * @return equipo al que pertenece el usuario
     * @throws ResourceNotFoundException si el usuario no pertenece a ningún equipo
     * @throws BusinessException si la posición está ocupada por otro miembro
     */
    @Transactional
    public Team updateMyPosition(LanePosition newPosition, User user) {
        TeamMember membership = teamMemberRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("No perteneces a ningún equipo."));

        Team team = membership.getTeam();

        boolean taken = teamMemberRepository.findByTeamId(team.getId()).stream()
                .anyMatch(m -> !m.getUser().getId().equals(user.getId()) && m.getPosition() == newPosition);

        if (taken) {
            throw new BusinessException("La posición " + newPosition + " ya está ocupada.");
        }

        membership.setPosition(newPosition);
        teamMemberRepository.save(membership);
        return team;
    }

    /**
     * Permite al usuario abandonar su equipo. Si era capitán, se reasigna el capitán al miembro más antiguo;
     * si no queda ningún miembro, el equipo se marca como inactivo (soft delete).
     *
     * @param user usuario autenticado
     * @throws ResourceNotFoundException si el usuario no pertenece a ningún equipo
     */
    @Transactional
    public void leaveTeam(User user) {
        TeamMember membership = teamMemberRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("No perteneces a ningún equipo."));

        Team team = membership.getTeam();
        Integer teamId = team.getId();

        boolean isCaptain = team.getCaptain() != null && team.getCaptain().getId().equals(user.getId());

        // Eliminar la membresía primero
        teamMemberRepository.delete(membership);

        // Cargar miembros restantes
        java.util.List<TeamMember> remaining = teamMemberRepository.findByTeamId(teamId);

        if (remaining.isEmpty()) {
            // Si no queda nadie, desactivar (soft delete) para evitar problemas de FK (matches/participants).
            team.setActive(false);
            team.setCaptain(null);
            teamRepository.save(team);
            return;
        }

        if (isCaptain) {
            // Reasignar capitán al miembro más antiguo (joinedAt más pequeño)
            TeamMember nextCaptainMember = remaining.stream()
                    .min(java.util.Comparator.comparing(TeamMember::getJoinedAt))
                    .orElse(remaining.get(0));
            team.setCaptain(nextCaptainMember.getUser());
            teamRepository.save(team);
        }
    }
}
