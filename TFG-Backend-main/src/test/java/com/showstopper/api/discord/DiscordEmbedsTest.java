package com.showstopper.api.discord;

import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DiscordEmbedsTest {

    @Test
    void maskEmail_hidesMiddleOfLocalPart() {
        assertThat(DiscordEmbeds.maskEmail("john.doe@example.com")).isEqualTo("j***e@example.com");
    }

    @Test
    void matchResultFinished_includesWinnerAndScore() {
        Team winner = Team.builder().name("Alpha").build();
        Match match = Match.builder()
                .id(42)
                .status(MatchStatus.FINISHED)
                .scoreA(2)
                .scoreB(1)
                .teamA(Team.builder().name("Alpha").build())
                .teamB(Team.builder().name("Beta").build())
                .winner(winner)
                .tournament(Tournament.builder().name("Spring Cup").build())
                .round(2)
                .build();

        var embed = DiscordEmbeds.matchResultFinished(match);

        assertThat(embed.getTitle()).isEqualTo("Resultado registrado");
        assertThat(embed.getDescription()).contains("Alpha").contains("2").contains("1").contains("Beta");
        assertThat(embed.getFields()).anyMatch(f -> "Ganador".equals(f.getName()) && "Alpha".equals(f.getValue()));
    }

    @Test
    void profileLinked_usesSummonerOrPlaceholder() {
        User user = User.builder()
                .email("a@b.com")
                .riotSummonerName(null)
                .build();

        var embed = DiscordEmbeds.profileLinked(user);

        assertThat(embed.getFields()).anyMatch(f ->
                "Invocador".equals(f.getName()) && f.getValue().contains("sin vincular"));
    }
}
