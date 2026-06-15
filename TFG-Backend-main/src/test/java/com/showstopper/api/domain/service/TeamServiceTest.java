package com.showstopper.api.domain.service;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.domain.model.LanePosition;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TeamRepository;
import com.showstopper.api.domain.service.mapper.TeamMapper;
import com.showstopper.api.web.dto.CreateTeamRequest;
import com.showstopper.api.web.dto.JoinTeamRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class TeamServiceTest {

    @Mock
    private TeamRepository teamRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TeamMapper teamMapper;

    @InjectMocks
    private TeamService teamService;

    @Test
    void createTeam_throwsWhenUserAlreadyInTeam() {
        User user = User.builder().id(1).build();
        CreateTeamRequest req = new CreateTeamRequest();
        req.setName("Team");

        when(teamMemberRepository.findByUser(user)).thenReturn(Optional.of(TeamMember.builder().build()));

        assertThatThrownBy(() -> teamService.createTeam(req, user))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Ya perteneces");

        verify(teamRepository, never()).save(any());
    }

    @Test
    void createTeam_savesTeamAndCaptainMembership() {
        User user = User.builder().id(1).build();
        CreateTeamRequest req = new CreateTeamRequest();
        req.setName("Team");
        req.setPosition(LanePosition.TOP);

        when(teamMemberRepository.findByUser(user)).thenReturn(Optional.empty());
        when(teamRepository.findActiveByName("Team")).thenReturn(Optional.empty());

        Team mapped = Team.builder().name("Team").build();
        when(teamMapper.toEntity(req)).thenReturn(mapped);

        Team saved = Team.builder().id(10).name("Team").build();
        when(teamRepository.save(any(Team.class))).thenReturn(saved);

        Team result = teamService.createTeam(req, user);

        assertThat(result.getId()).isEqualTo(10);

        ArgumentCaptor<TeamMember> memberCaptor = ArgumentCaptor.forClass(TeamMember.class);
        verify(teamMemberRepository).save(memberCaptor.capture());
        TeamMember member = memberCaptor.getValue();
        assertThat(member.getTeam().getId()).isEqualTo(10);
        assertThat(member.getUser().getId()).isEqualTo(1);
        assertThat(member.getPosition()).isEqualTo(LanePosition.TOP);
    }

    @Test
    void joinTeam_throwsWhenPositionTaken() {
        User user = User.builder().id(1).build();
        JoinTeamRequest req = new JoinTeamRequest();
        req.setTeamId(10);
        req.setPosition(LanePosition.MID);

        Team team = Team.builder().id(10).active(true).build();

        when(teamMemberRepository.findByUser(user)).thenReturn(Optional.empty());
        when(teamRepository.findById(10)).thenReturn(Optional.of(team));
        when(teamMemberRepository.findByTeamId(10))
                .thenReturn(List.of(TeamMember.builder().position(LanePosition.MID).build()));

        assertThatThrownBy(() -> teamService.joinTeam(req, user))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya está ocupada");

        verify(teamMemberRepository, never()).save(any(TeamMember.class));
    }

    @Test
    void kickMember_throwsWhenNotCaptain() {
        User captain = User.builder().id(1).build();
        User currentUser = User.builder().id(2).build();
        Team team = Team.builder().id(10).captain(captain).build();

        when(teamRepository.findById(10)).thenReturn(Optional.of(team));

        assertThatThrownBy(() -> teamService.kickMember(10, 3, currentUser))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Solo el capitán");
    }

    @Test
    void leaveTeam_deactivatesTeamWhenLastMemberLeaves() {
        User user = User.builder().id(1).build();
        Team team = Team.builder().id(10).captain(user).active(true).build();
        TeamMember membership = TeamMember.builder().id(100).team(team).user(user).build();

        when(teamMemberRepository.findByUser(user)).thenReturn(Optional.of(membership));
        when(teamMemberRepository.findByTeamId(10)).thenReturn(List.of());

        teamService.leaveTeam(user);

        verify(teamMemberRepository).delete(membership);
        verify(teamRepository).save(argThat(t -> t.getId().equals(10) && Boolean.FALSE.equals(t.getActive()) && t.getCaptain() == null));
    }

    @Test
    void leaveTeam_reassignsCaptainToOldestMember() {
        User captain = User.builder().id(1).build();
        Team team = Team.builder().id(10).captain(captain).active(true).build();
        TeamMember membershipCaptain = TeamMember.builder().id(100).team(team).user(captain).build();

        User u2 = User.builder().id(2).build();
        User u3 = User.builder().id(3).build();
        TeamMember m2 = TeamMember.builder().user(u2).joinedAt(LocalDateTime.parse("2020-01-01T00:00:00")).build();
        TeamMember m3 = TeamMember.builder().user(u3).joinedAt(LocalDateTime.parse("2021-01-01T00:00:00")).build();

        when(teamMemberRepository.findByUser(captain)).thenReturn(Optional.of(membershipCaptain));
        when(teamMemberRepository.findByTeamId(10)).thenReturn(List.of(m3, m2));

        teamService.leaveTeam(captain);

        verify(teamRepository).save(argThat(t -> t.getCaptain() != null && t.getCaptain().getId().equals(2)));
    }

    @Test
    void updateMyPosition_throwsWhenNotInAnyTeam() {
        User user = User.builder().id(1).build();
        when(teamMemberRepository.findByUser(user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> teamService.updateMyPosition(LanePosition.JUNGLE, user))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("No perteneces");
    }
}

