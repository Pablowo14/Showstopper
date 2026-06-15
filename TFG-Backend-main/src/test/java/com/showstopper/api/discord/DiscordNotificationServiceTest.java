package com.showstopper.api.discord;

import com.showstopper.api.domain.model.*;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiscordNotificationServiceTest {

    @Mock
    private DiscordBotLifecycle botLifecycle;
    @Mock
    private TeamMemberRepository teamMemberRepository;

    @InjectMocks
    private DiscordNotificationService notificationService;

    @Test
    void notifyMatchScheduled_skipsFinishedByesWithoutDm() {
        Team a = Team.builder().id(1).name("A").build();
        Team b = Team.builder().id(2).name("B").build();
        Match bye = Match.builder()
                .status(MatchStatus.FINISHED)
                .teamA(a)
                .teamB(b)
                .tournament(Tournament.builder().name("Cup").build())
                .round(1)
                .build();

        notificationService.notifyMatchScheduled(bye);

        verifyNoInteractions(teamMemberRepository);
        verifyNoInteractions(botLifecycle);
    }

    @Test
    void notifyMatchResultFinished_skipsWhenNotFinished() {
        Match match = Match.builder().status(MatchStatus.ONGOING).build();

        notificationService.notifyMatchResultFinished(match);

        verifyNoInteractions(teamMemberRepository);
    }
}
