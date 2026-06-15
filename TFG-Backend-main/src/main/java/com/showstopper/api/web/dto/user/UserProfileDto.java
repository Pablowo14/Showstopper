package com.showstopper.api.web.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDto {
    private Integer id;
    private String username;
    private String email;
    private String riotSummonerName;
    private Integer profileIconId;
    private String rankTier;
    private String rankDivision;
    private Integer leaguePoints;
    private Integer arenaElo;
    private Integer soloWins;
    private Integer soloLosses;
    private String winRate;
    private Boolean isAdmin;
    private String discordId;
    /** true si el usuario puede usar login email/contraseña (no solo Discord OAuth). */
    private Boolean canLoginWithPassword;
}
