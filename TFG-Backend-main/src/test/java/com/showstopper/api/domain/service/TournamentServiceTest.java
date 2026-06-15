package com.showstopper.api.domain.service;

import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentParticipant;
import com.showstopper.api.domain.model.TournamentStatus;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentParticipantRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.discord.DiscordNotificationService;
import com.showstopper.api.domain.service.mapper.TournamentMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TournamentServiceTest {

    @Mock
    private TournamentRepository tournamentRepository;
    @Mock
    private TournamentMapper tournamentMapper;
    @Mock
    private MatchRepository matchRepository;
    @Mock
    private TournamentParticipantRepository participantRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private DiscordNotificationService discordNotificationService;

    @InjectMocks
    private TournamentService tournamentService;

    @Test
    void updateStatus_finishedWithUnfinishedMatches_notifiesDiscordUsers() {
        Tournament t = Tournament.builder().id(5).name("Cup").status(TournamentStatus.ONGOING).build();
        when(tournamentRepository.findById(5)).thenReturn(Optional.of(t));
        when(tournamentRepository.save(t)).thenReturn(t);

        Match m1 = Match.builder().status(MatchStatus.PENDING).build();
        Match m2 = Match.builder().status(MatchStatus.FINISHED).build();
        when(matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(5)).thenReturn(List.of(m1, m2));

        User captain = User.builder().discordId("captain-discord").build();
        Team team = Team.builder().id(10).captain(captain).build();
        TournamentParticipant p = TournamentParticipant.builder().team(team).build();
        when(participantRepository.findByTournamentId(5)).thenReturn(List.of(p));

        User memberUser = User.builder().discordId("member-discord").build();
        TeamMember member = TeamMember.builder().user(memberUser).build();
        when(teamMemberRepository.findByTeamId(10)).thenReturn(List.of(member));

        tournamentService.updateStatus(5, TournamentStatus.FINISHED);

        verify(discordNotificationService).sendText(eq("captain-discord"), contains("aún hay"));
        verify(discordNotificationService).sendText(eq("member-discord"), contains("aún hay"));
    }
}

