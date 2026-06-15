package com.showstopper.api.web.dto.riot;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PlayerPublicProfileDto {
    private String  gameName;
    private String  tagLine;
    private Integer profileIconId;
    private Integer summonerLevel;
    private String  rankTier;
    private String  rankDivision;
    private Integer leaguePoints;
    private Integer wins;
    private Integer losses;
    private String  winRate;
    private List<RecentMatchDto> recentMatches;
}
