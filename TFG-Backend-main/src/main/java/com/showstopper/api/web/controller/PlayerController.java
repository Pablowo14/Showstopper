package com.showstopper.api.web.controller;

import com.showstopper.api.domain.service.RiotApiService;
import com.showstopper.api.web.dto.riot.PlayerPublicProfileDto;
import com.showstopper.api.web.dto.riot.RecentMatchDto;
import com.showstopper.api.web.dto.riot.RiotAccountDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/players")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class PlayerController {

    private final RiotApiService riotApiService;

    @GetMapping("/matches")
    /**
     * Devuelve el historial reciente de partidas de un jugador (Riot).
     */
    public ResponseEntity<List<RecentMatchDto>> getPlayerMatches(
            @RequestParam String gameName,
            @RequestParam String tagLine,
            @RequestParam(defaultValue = "0")  int offset,
            @RequestParam(defaultValue = "5")  int count) {
        RiotAccountDto account = riotApiService.getAccount(gameName, tagLine);
        List<RecentMatchDto> matches = riotApiService.getRecentMatches(account.getPuuid(), offset, count);
        return ResponseEntity.ok(matches);
    }

    @GetMapping("/search")
    /**
     * Busca un jugador en Riot y devuelve un perfil público con rango y partidas recientes.
     */
    public ResponseEntity<PlayerPublicProfileDto> searchPlayer(
            @RequestParam String gameName,
            @RequestParam String tagLine) {
        RiotAccountDto account = riotApiService.getAccount(gameName, tagLine);
        String puuid = account.getPuuid();

        Map<String, Object> summonerInfo = riotApiService.getSummonerInfo(puuid);

        if (summonerInfo == null || !summonerInfo.containsKey("profileIconId")) {
            summonerInfo = riotApiService.getSummonerBySummonerName(account.getGameName());
        }

        Integer profileIconId = null;
        Integer summonerLevel = null;
        if (summonerInfo != null) {
            if (summonerInfo.get("profileIconId") instanceof Number)
                profileIconId = ((Number) summonerInfo.get("profileIconId")).intValue();
            if (summonerInfo.get("summonerLevel") instanceof Number)
                summonerLevel = ((Number) summonerInfo.get("summonerLevel")).intValue();
        }

        List<Map<String, Object>> leagues = riotApiService.getLeagueEntriesByPuuid(puuid);
        if (leagues.isEmpty() && summonerInfo != null) {
            String summonerId = (String) summonerInfo.get("id");
            if (summonerId != null) leagues = riotApiService.getLeagueEntries(summonerId);
        }

        String rankTier = "UNRANKED";
        String rankDivision = "";
        int leaguePoints = 0;
        int wins = 0;
        int losses = 0;

        for (Map<String, Object> entry : leagues) {
            if ("RANKED_SOLO_5x5".equals(entry.get("queueType"))) {
                rankTier     = (String) entry.get("tier");
                rankDivision = (String) entry.get("rank");
                if (entry.get("leaguePoints") instanceof Number)
                    leaguePoints = ((Number) entry.get("leaguePoints")).intValue();
                if (entry.get("wins") instanceof Number)
                    wins = ((Number) entry.get("wins")).intValue();
                if (entry.get("losses") instanceof Number)
                    losses = ((Number) entry.get("losses")).intValue();
                break;
            }
        }

        int total = wins + losses;
        String winRate = total > 0 ? Math.round((double) wins / total * 100) + "%" : "0%";

        List<RecentMatchDto> recentMatches = riotApiService.getRecentMatches(puuid, 0, 5);

        PlayerPublicProfileDto profile = PlayerPublicProfileDto.builder()
                .gameName(account.getGameName())
                .tagLine(account.getTagLine())
                .profileIconId(profileIconId)
                .summonerLevel(summonerLevel)
                .rankTier(rankTier)
                .rankDivision(rankDivision)
                .leaguePoints(leaguePoints)
                .wins(wins)
                .losses(losses)
                .winRate(winRate)
                .recentMatches(recentMatches)
                .build();

        return ResponseEntity.ok(profile);
    }
}
