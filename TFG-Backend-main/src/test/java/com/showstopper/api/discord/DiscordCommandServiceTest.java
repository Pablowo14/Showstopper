package com.showstopper.api.discord;

import com.showstopper.api.domain.model.*;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiscordCommandServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private TournamentRepository tournamentRepository;
    @Mock
    private MatchRepository matchRepository;

    @InjectMocks
    private DiscordCommandService commandService;

    @Test
    void findUpcomingMatches_returnsPendingForTeamInOngoingTournaments() {
        Team myTeam = Team.builder().id(10).name("MyTeam").build();
        Team rival = Team.builder().id(11).name("Rivals").build();
        Tournament t = Tournament.builder().id(1).name("Cup").status(TournamentStatus.ONGOING).build();
        Match pending = Match.builder()
                .id(100)
                .round(1)
                .status(MatchStatus.PENDING)
                .teamA(myTeam)
                .teamB(rival)
                .tournament(t)
                .build();
        Match finished = Match.builder()
                .id(101)
                .status(MatchStatus.FINISHED)
                .teamA(myTeam)
                .teamB(rival)
                .tournament(t)
                .build();

        when(tournamentRepository.findByStatus(TournamentStatus.ONGOING)).thenReturn(List.of(t));
        when(matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(1))
                .thenReturn(List.of(pending, finished));

        List<DiscordCommandService.UpcomingMatchView> upcoming = commandService.findUpcomingMatches(10);

        assertThat(upcoming).hasSize(1);
        assertThat(upcoming.get(0).rival()).isEqualTo("Rivals");
        assertThat(upcoming.get(0).tournamentName()).isEqualTo("Cup");
    }

    @Test
    void unlinkDiscord_clearsDiscordId() {
        User user = User.builder().id(1).discordId("123").build();
        when(userRepository.findByDiscordId("123")).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        commandService.unlinkDiscord("123");

        assertThat(user.getDiscordId()).isNull();
        verify(userRepository).save(user);
    }
}
