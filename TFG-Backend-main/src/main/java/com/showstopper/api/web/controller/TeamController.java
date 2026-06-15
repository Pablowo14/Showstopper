package com.showstopper.api.web.controller;

import com.showstopper.api.web.dto.CreateTeamRequest;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.web.dto.TeamSummaryDto;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.service.TeamService;
import com.showstopper.api.web.dto.TeamDetailDto;
import com.showstopper.api.web.dto.TeamMemberDto;
import com.showstopper.api.web.dto.UserLiteDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.showstopper.api.web.dto.JoinTeamRequest;
import com.showstopper.api.web.dto.UpdatePositionRequest;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/teams")
@RequiredArgsConstructor
/**
 * Controlador REST de equipos.
 *
 * <p>Permite crear y buscar equipos, consultar el equipo del usuario autenticado,
 * unirse/abandonar y gestionar miembros (acciones de capitán).</p>
 */
public class TeamController {

    private final TeamService teamService;
    private final TeamMemberRepository teamMemberRepository;

    /**
     * Crea un nuevo equipo y asigna al usuario autenticado como capitán.
     *
     * @param request datos del equipo
     * @param user usuario autenticado (será el capitán)
     * @return equipo creado
     */
    @PostMapping
    public ResponseEntity<TeamDetailDto> createTeam(
            @Valid @RequestBody CreateTeamRequest request,
            @AuthenticationPrincipal User user // Spring inyecta el usuario del Token
    ) {
        Team created = teamService.createTeam(request, user);
        return ResponseEntity.ok(toDetailDto(created));
    }

    /**
     * Lista/busca equipos por nombre o tag.
     *
     * @param q texto de búsqueda (nombre o tag)
     * @param page página (0-based)
     * @param size tamaño de página
     */
    @GetMapping
    public ResponseEntity<org.springframework.data.domain.Page<TeamSummaryDto>> listTeams(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        var teamsPage = teamService.searchTeams(q, org.springframework.data.domain.PageRequest.of(page, size));
        var dtoPage = teamsPage.map(t -> TeamSummaryDto.builder()
                .id(t.getId())
                .name(t.getName())
                .tag(t.getTag())
                .memberCount((int) teamMemberRepository.countByTeamId(t.getId()))
                .captainUsername(t.getCaptain() != null ? (t.getCaptain().getRiotSummonerName() != null ? t.getCaptain().getRiotSummonerName() : t.getCaptain().getPublicUsername()) : null)
                .build());
        return ResponseEntity.ok(dtoPage);
    }

    /**
     * Obtiene el equipo del usuario autenticado.
     *
     * @param user usuario autenticado
     * @return equipo del usuario o null si no pertenece a ninguno
     */
    @GetMapping("/me")
    public ResponseEntity<TeamDetailDto> getMyTeam(@AuthenticationPrincipal User user) {
        return teamMemberRepository.findByUser(user)
                .map(member -> ResponseEntity.ok(toDetailDto(member.getTeam())))
                .orElse(ResponseEntity.ok(null));
    }

    /**
     * Solicita unirse a un equipo en una posición concreta.
     *
     * @param request id del equipo y posición solicitada
     * @param user usuario autenticado
     * @return equipo actualizado
     */
    @PostMapping("/join")
    public ResponseEntity<TeamDetailDto> joinTeam(
            @Valid @RequestBody JoinTeamRequest request,
            @AuthenticationPrincipal User user) {
        Team team = teamService.joinTeam(request, user);
        return ResponseEntity.ok(toDetailDto(team));
    }

    /**
     * Cambia la posición del usuario dentro de su equipo actual.
     *
     * @param request nueva posición solicitada
     * @param user usuario autenticado
     * @return detalle del equipo actualizado
     */
    @PatchMapping("/me/position")
    public ResponseEntity<TeamDetailDto> updateMyPosition(
            @Valid @RequestBody UpdatePositionRequest request,
            @AuthenticationPrincipal User user
    ) {
        Team team = teamService.updateMyPosition(request.getPosition(), user);
        return ResponseEntity.ok(toDetailDto(team));
    }

    /**
     * Abandona el equipo actual. Si el usuario es capitán, se reasigna automáticamente.
     *
     * @param user usuario autenticado
     * @return mensaje de confirmación
     */
    @DeleteMapping("/me/leave")
    public ResponseEntity<?> leaveTeam(@AuthenticationPrincipal User user) {
        teamService.leaveTeam(user);
        return ResponseEntity.ok().body("Has abandonado el equipo.");
    }

    /**
     * Expulsa a un miembro de un equipo (acción del capitán).
     *
     * @param teamId id del equipo
     * @param userId id del usuario a expulsar
     * @param currentUser usuario autenticado que solicita la expulsión
     * @return mensaje de confirmación
     */
    @DeleteMapping("/{teamId}/members/{userId}")
    public ResponseEntity<?> kickMember(
            @PathVariable Integer teamId,
            @PathVariable Integer userId,
            @AuthenticationPrincipal User currentUser) {
        teamService.kickMember(teamId, userId, currentUser);
        return ResponseEntity.ok().body("Jugador expulsado del equipo correctamente.");
    }

    // NOTE: Controllers should avoid returning JPA entities directly when they contain lazy collections,
    // to prevent serialization issues (e.g. ConcurrentModificationException).
    /**
     * Convierte una entidad {@link Team} en un DTO de detalle apto para serialización.
     *
     * @param team entidad del equipo
     * @return DTO con capitán y miembros (ordenados por fecha de unión)
     */
    private TeamDetailDto toDetailDto(Team team) {
        if (team == null) return null;

        var captain = team.getCaptain() == null ? null : UserLiteDto.builder()
                .id(team.getCaptain().getId())
                .username(team.getCaptain().getPublicUsername())
                .riotSummonerName(team.getCaptain().getRiotSummonerName())
                .build();

        List<TeamMember> members = teamMemberRepository.findByTeamId(team.getId());
        members.sort(Comparator.comparing(TeamMember::getJoinedAt, Comparator.nullsLast(Comparator.naturalOrder())));

        var memberDtos = members.stream().map(m -> TeamMemberDto.builder()
                .id(m.getId())
                .position(m.getPosition())
                .joinedAt(m.getJoinedAt())
                .user(m.getUser() == null ? null : UserLiteDto.builder()
                        .id(m.getUser().getId())
                        .username(m.getUser().getPublicUsername())
                        .riotSummonerName(m.getUser().getRiotSummonerName())
                        .build())
                .build()).toList();

        return TeamDetailDto.builder()
                .id(team.getId())
                .name(team.getName())
                .tag(team.getTag())
                .logoUrl(team.getLogoUrl())
                .captain(captain)
                .members(memberDtos)
                .build();
    }
}
