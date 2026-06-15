package com.showstopper.api.domain.service;

import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RankingServiceTest {

    private final RankingService rankingService = new RankingService();

    @Test
    void getTeamRankScore_nullTeam_returnsZero() {
        assertThat(rankingService.getTeamRankScore(null)).isZero();
    }

    @Test
    void getTeamRankScore_emptyTeam_returnsZero() {
        assertThat(rankingService.getTeamRankScore(Team.builder().build())).isZero();
    }

    @Test
    void getTeamRankScore_goldDivisionII() {
        User captain = User.builder()
                .id(1)
                .rankTier("GOLD")
                .rankDivision("II")
                .build();
        Team team = Team.builder().captain(captain).build();

        int score = rankingService.getTeamRankScore(team);

        assertThat(score).isEqualTo(3 * 4 + 2);
    }

    @Test
    void getTeamRankScore_challengerCaptain() {
        User captain = User.builder().id(1).rankTier("CHALLENGER").rankDivision("I").build();
        Team team = Team.builder().captain(captain).build();

        assertThat(rankingService.getTeamRankScore(team)).isEqualTo(8 * 4 + 3);
    }

    @Test
    void getTeamRankScore_averagesCaptainAndMembers() {
        User captain = User.builder().id(1).rankTier("SILVER").rankDivision("IV").build();
        User member = User.builder().id(2).rankTier("GOLD").rankDivision("I").build();
        TeamMember tm = TeamMember.builder().user(member).build();
        Set<TeamMember> members = new HashSet<>();
        members.add(tm);
        Team team = Team.builder().captain(captain).members(members).build();

        int score = rankingService.getTeamRankScore(team);

        int silverIv = 2 * 4;
        int goldI = 3 * 4 + 3;
        assertThat(score).isEqualTo((silverIv + goldI) / 2);
    }

    @Test
    void getTeamRankScore_numericDivision() {
        User captain = User.builder().id(1).rankTier("PLATINUM").rankDivision("2").build();
        Team team = Team.builder().captain(captain).build();

        assertThat(rankingService.getTeamRankScore(team)).isEqualTo(4 * 4 + 2);
    }
}
