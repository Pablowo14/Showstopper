package com.showstopper.api.web.dto.riot;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class RecentMatchDto {
    private String  matchId;
    private String  championName;
    private Integer champLevel;
    private Integer kills;
    private Integer deaths;
    private Integer assists;
    private Boolean win;
    private Integer cs;
    private Long    gameDuration;   // segundos
    private String  gameMode;
    private Long    gameCreation;   // epoch ms
    private String  teamPosition;   // TOP | JUNGLE | MID | BOTTOM | UTILITY

    // Build: 7 items (item0..item6, 0 = vacío)
    private List<Integer> items;

    // Hechizos de invocador (IDs Riot)
    private Integer summoner1Id;
    private Integer summoner2Id;

    // Stats adicionales
    private Integer visionScore;
    private Integer goldEarned;
    private Double  kdaRatio;       // (K + A) / max(D,1)
}
