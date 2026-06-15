package com.showstopper.api.domain.service;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.domain.model.*;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TeamRepository;
import com.showstopper.api.domain.repository.TournamentParticipantRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.web.dto.ParticipantResponse;
import com.showstopper.api.web.dto.RegisterParticipantRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TournamentParticipantServiceTest {

    @Mock private TournamentParticipantRepository participantRepository;
    @Mock private TournamentRepository tournamentRepository;
    @Mock private TeamRepository teamRepository;
    @Mock private TeamMemberRepository teamMemberRepository;

    @InjectMocks
    private TournamentParticipantService service;

    @Test
    void registerTeam_throwsWhenTournamentMissing() {
        when(tournamentRepository.findById(1)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registerTeam(1, new RegisterParticipantRequest(), User.builder().id(1).build()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void registerTeam_throwsWhenTournamentNotOpen() {
        Tournament t = Tournament.builder().id(1).status(TournamentStatus.ONGOING).build();
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> service.registerTeam(1, req(10), captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no está abierto");
    }

    @Test
    void registerTeam_throwsWhenNotCaptain() {
        Tournament t = openTournament(1);
        Team team = teamWithCaptain(10, 99);
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));

        assertThatThrownBy(() -> service.registerTeam(1, req(10), captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("capitán");
    }

    @Test
    void registerTeam_throwsWhenAlreadyRegistered() {
        Tournament t = openTournament(1);
        Team team = teamWithCaptain(10, 1);
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));
        when(participantRepository.existsByTournamentIdAndTeamId(1, 10)).thenReturn(true);

        assertThatThrownBy(() -> service.registerTeam(1, req(10), captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya está inscrito");
    }

    @Test
    void registerTeam_throwsWhenLessThanFivePlayers() {
        Tournament t = openTournament(1);
        Team team = teamWithCaptain(10, 1);
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));
        when(participantRepository.existsByTournamentIdAndTeamId(1, 10)).thenReturn(false);
        when(teamMemberRepository.findByTeamId(10)).thenReturn(List.of());

        assertThatThrownBy(() -> service.registerTeam(1, req(10), captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("5 integrantes");
    }

    @Test
    void registerTeam_throwsWhenRiotNotLinkedForAll() {
        Tournament t = openTournament(1);
        Team team = teamWithCaptain(10, 1);
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));
        when(participantRepository.existsByTournamentIdAndTeamId(1, 10)).thenReturn(false);
        when(teamMemberRepository.findByTeamId(10)).thenReturn(fiveMembersWithoutRiot(10));

        assertThatThrownBy(() -> service.registerTeam(1, req(10), captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Riot vinculada");
    }

    @Test
    void registerTeam_throwsWhenTournamentFull() {
        Tournament t = openTournament(1);
        t.setMaxTeams(2);
        Team team = teamWithCaptain(10, 1);
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));
        when(participantRepository.existsByTournamentIdAndTeamId(1, 10)).thenReturn(false);
        when(teamMemberRepository.findByTeamId(10)).thenReturn(fiveMembersWithRiot(10, 1));
        when(participantRepository.countByTournamentId(1)).thenReturn(2L);

        assertThatThrownBy(() -> service.registerTeam(1, req(10), captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("completo");
    }

    @Test
    void registerTeam_savesParticipant() {
        Tournament t = openTournament(1);
        t.setMaxTeams(8);
        Team team = teamWithCaptain(10, 1);
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));
        when(participantRepository.existsByTournamentIdAndTeamId(1, 10)).thenReturn(false);
        when(teamMemberRepository.findByTeamId(10)).thenReturn(fiveMembersWithRiot(10, 1));
        when(participantRepository.countByTournamentId(1)).thenReturn(0L);

        TournamentParticipant saved = TournamentParticipant.builder()
                .id(100)
                .tournament(t)
                .team(team)
                .registeredAt(LocalDateTime.now())
                .build();
        when(participantRepository.save(any(TournamentParticipant.class))).thenReturn(saved);

        ParticipantResponse resp = service.registerTeam(1, req(10), captain(1));

        assertThat(resp.getId()).isEqualTo(100);
        assertThat(resp.getTeamName()).isEqualTo("Team10");
        verify(participantRepository).save(any(TournamentParticipant.class));
    }

    @Test
    void listParticipants_mapsTeams() {
        Team team = Team.builder().id(10).name("Alpha").build();
        TournamentParticipant p = TournamentParticipant.builder()
                .id(5)
                .team(team)
                .registeredAt(LocalDateTime.parse("2025-01-01T10:00:00"))
                .build();
        when(participantRepository.findByTournamentId(1)).thenReturn(List.of(p));

        List<ParticipantResponse> list = service.listParticipants(1);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).getTeamId()).isEqualTo(10);
        assertThat(list.get(0).getTeamName()).isEqualTo("Alpha");
    }

    @Test
    void unregisterTeam_throwsWhenNotFound() {
        when(participantRepository.findByTournamentIdAndTeamId(1, 10)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.unregisterTeam(1, 10, captain(1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void unregisterTeam_throwsWhenNoPermission() {
        Team team = teamWithCaptain(10, 99);
        TournamentParticipant p = TournamentParticipant.builder().id(1).team(team).build();
        when(participantRepository.findByTournamentIdAndTeamId(1, 10)).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> service.unregisterTeam(1, 10, captain(1)))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("permiso");
    }

    @Test
    void unregisterTeam_deletesAsCaptain() {
        Team team = teamWithCaptain(10, 1);
        TournamentParticipant p = TournamentParticipant.builder().id(1).team(team).build();
        when(participantRepository.findByTournamentIdAndTeamId(1, 10)).thenReturn(Optional.of(p));

        service.unregisterTeam(1, 10, captain(1));

        verify(participantRepository).delete(p);
    }

    @Test
    void unregisterTeam_deletesAsAdmin() {
        Team team = teamWithCaptain(10, 99);
        TournamentParticipant p = TournamentParticipant.builder().id(1).team(team).build();
        when(participantRepository.findByTournamentIdAndTeamId(1, 10)).thenReturn(Optional.of(p));

        User admin = User.builder().id(1).role(Role.ADMIN).build();
        service.unregisterTeam(1, 10, admin);

        verify(participantRepository).delete(p);
    }

    @Test
    void adminRemoveParticipant_deletes() {
        TournamentParticipant p = TournamentParticipant.builder().id(7).build();
        when(participantRepository.findById(7)).thenReturn(Optional.of(p));

        service.adminRemoveParticipant(7);

        verify(participantRepository).delete(p);
    }

    private static RegisterParticipantRequest req(int teamId) {
        RegisterParticipantRequest r = new RegisterParticipantRequest();
        r.setTeamId(teamId);
        return r;
    }

    private static User captain(int id) {
        return User.builder().id(id).role(Role.USER).build();
    }

    private static Tournament openTournament(int id) {
        return Tournament.builder().id(id).status(TournamentStatus.OPEN).maxTeams(16).build();
    }

    private static Team teamWithCaptain(int teamId, int captainId) {
        User cap = User.builder().id(captainId).riotPuuid("puuid-" + captainId).build();
        return Team.builder().id(teamId).name("Team" + teamId).captain(cap).build();
    }

    private static List<TeamMember> fiveMembersWithRiot(int teamId, int captainId) {
        return List.of(
                member(teamId, captainId + 1),
                member(teamId, captainId + 2),
                member(teamId, captainId + 3),
                member(teamId, captainId + 4)
        );
    }

    private static List<TeamMember> fiveMembersWithoutRiot(int teamId) {
        return List.of(
                TeamMember.builder().team(Team.builder().id(teamId).build())
                        .user(User.builder().id(2).build()).build(),
                TeamMember.builder().team(Team.builder().id(teamId).build())
                        .user(User.builder().id(3).build()).build(),
                TeamMember.builder().team(Team.builder().id(teamId).build())
                        .user(User.builder().id(4).build()).build(),
                TeamMember.builder().team(Team.builder().id(teamId).build())
                        .user(User.builder().id(5).build()).build()
        );
    }

    private static TeamMember member(int teamId, int userId) {
        return TeamMember.builder()
                .team(Team.builder().id(teamId).build())
                .user(User.builder().id(userId).riotPuuid("puuid-" + userId).build())
                .build();
    }
}
