package com.showstopper.api.domain.service;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentParticipant;
import com.showstopper.api.domain.model.TournamentStatus;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentParticipantRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.discord.DiscordNotificationService;
import com.showstopper.api.web.dto.ReportMatchResultRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock
    private MatchRepository matchRepository;
    @Mock
    private TournamentRepository tournamentRepository;
    @Mock
    private TournamentParticipantRepository participantRepository;
    @Mock
    private TeamMemberRepository teamMemberRepository;
    @Mock
    private RankingService rankingService;
    @Mock
    private RiotApiService riotApiService;
    @Mock
    private DiscordNotificationService discordNotificationService;

    @InjectMocks
    private MatchService matchService;

    @Test
    void generateBracket_throwsWhenTournamentNotOngoing() {
        Tournament t = Tournament.builder().id(1).status(TournamentStatus.DRAFT).build();
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));

        assertThatThrownBy(() -> matchService.generateBracket(1, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ONGOING");
    }

    @Test
    void generateBracket_createsFirstRoundAndHandlesByes() {
        Tournament t = Tournament.builder().id(1).name("Cup").status(TournamentStatus.ONGOING).build();
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));

        Team a = Team.builder().id(10).name("A").build();
        Team b = Team.builder().id(11).name("B").build();
        Team c = Team.builder().id(12).name("C").build();
        when(participantRepository.findByTournamentId(1)).thenReturn(List.of(
                TournamentParticipant.builder().team(a).build(),
                TournamentParticipant.builder().team(b).build(),
                TournamentParticipant.builder().team(c).build()
        ));

        when(matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(1)).thenReturn(List.of());

        // Return the same match instance (as if persisted)
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));

        List<Match> created = matchService.generateBracket(1, false);

        // 3 teams -> next power of 2 is 4 -> first round matches = 2
        assertThat(created).hasSize(2);

        // At least one match should be a BYE (FINISHED) because we padded to 4 slots.
        assertThat(created.stream().anyMatch(m -> m.getStatus() == MatchStatus.FINISHED)).isTrue();
        assertThat(created.stream().allMatch(m -> m.getRound() == 1)).isTrue();
    }

    @Test
    void generateBracket_throwsWhenBracketAlreadyExists() {
        Tournament t = Tournament.builder().id(1).status(TournamentStatus.ONGOING).build();
        when(tournamentRepository.findById(1)).thenReturn(Optional.of(t));
        when(participantRepository.findByTournamentId(1)).thenReturn(List.of(
                TournamentParticipant.builder().team(Team.builder().id(10).build()).build()
        ));
        when(matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(1))
                .thenReturn(List.of(Match.builder().id(99).build()));

        assertThatThrownBy(() -> matchService.generateBracket(1, false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya ha sido generado");
    }

    @Test
    void reportResult_setsOngoingWhenScoresMissing() {
        Match match = Match.builder().id(5).status(MatchStatus.PENDING).build();
        when(matchRepository.findById(5)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));

        ReportMatchResultRequest req = new ReportMatchResultRequest();
        req.setScoreA(null);
        req.setScoreB(null);

        Match updated = matchService.reportResult(5, req);

        assertThat(updated.getStatus()).isEqualTo(MatchStatus.ONGOING);
        verify(matchRepository).save(match);
    }

    @Test
    void reportResult_setsDisputedOnDraw() {
        Team a = Team.builder().id(1).build();
        Team b = Team.builder().id(2).build();
        Match match = Match.builder().id(6).status(MatchStatus.PENDING).teamA(a).teamB(b).build();
        when(matchRepository.findById(6)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));

        ReportMatchResultRequest req = new ReportMatchResultRequest();
        req.setScoreA(1);
        req.setScoreB(1);

        Match updated = matchService.reportResult(6, req);

        assertThat(updated.getStatus()).isEqualTo(MatchStatus.DISPUTED);
        verify(matchRepository).save(match);
        verify(matchRepository, never()).save(argThat(m -> m.getStatus() == MatchStatus.FINISHED));
    }

    @Test
    void reportResult_finished_notifiesDiscord() {
        Tournament tournament = Tournament.builder().id(1).name("Cup").build();
        Team a = Team.builder().id(1).name("Alpha").build();
        Team b = Team.builder().id(2).name("Beta").build();
        Match match = Match.builder()
                .id(7)
                .status(MatchStatus.PENDING)
                .round(1)
                .position(1)
                .teamA(a)
                .teamB(b)
                .tournament(tournament)
                .build();
        when(matchRepository.findById(7)).thenReturn(Optional.of(match));
        when(matchRepository.save(any(Match.class))).thenAnswer(inv -> inv.getArgument(0));
        when(matchRepository.findByTournamentIdAndRoundAndPosition(1, 2, 1)).thenReturn(null);
        when(matchRepository.save(argThat(m -> m.getRound() != null && m.getRound() == 2)))
                .thenAnswer(inv -> inv.getArgument(0));

        ReportMatchResultRequest req = new ReportMatchResultRequest();
        req.setScoreA(2);
        req.setScoreB(0);

        matchService.reportResult(7, req);

        verify(discordNotificationService).notifyMatchResultFinished(match);
    }
}

