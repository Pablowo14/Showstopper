package com.showstopper.api.web.controller;

import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/leaderboard")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class LeaderboardController {

    private final UserRepository userRepository;

    private static final Map<String, Integer> TIER_ORDER = new HashMap<>();
    private static final Map<String, Integer> DIV_ORDER  = new HashMap<>();

    static {
        TIER_ORDER.put("CHALLENGER",   10);
        TIER_ORDER.put("GRANDMASTER",   9);
        TIER_ORDER.put("MASTER",        8);
        TIER_ORDER.put("DIAMOND",       7);
        TIER_ORDER.put("EMERALD",       6);
        TIER_ORDER.put("PLATINUM",      5);
        TIER_ORDER.put("GOLD",          4);
        TIER_ORDER.put("SILVER",        3);
        TIER_ORDER.put("BRONZE",        2);
        TIER_ORDER.put("IRON",          1);
        TIER_ORDER.put("UNRANKED",      0);

        DIV_ORDER.put("I",   4);
        DIV_ORDER.put("II",  3);
        DIV_ORDER.put("III", 2);
        DIV_ORDER.put("IV",  1);
    }

    @GetMapping
    /**
     * Devuelve la clasificación (leaderboard) de jugadores con Riot vinculado, ordenada por:
     * tier desc, división desc, victorias desc.
     *
     * @return lista de entradas de leaderboard con posición y datos de ranking
     */
    public ResponseEntity<List<Map<String, Object>>> getLeaderboard() {
        List<User> users = userRepository.findAllByRiotPuuidIsNotNull();

        users.sort((a, b) -> {
            int tierA = TIER_ORDER.getOrDefault(tierOf(a), 0);
            int tierB = TIER_ORDER.getOrDefault(tierOf(b), 0);
            if (tierA != tierB) return Integer.compare(tierB, tierA);

            int divA = DIV_ORDER.getOrDefault(divOf(a), 0);
            int divB = DIV_ORDER.getOrDefault(divOf(b), 0);
            if (divA != divB) return Integer.compare(divB, divA);

            return Integer.compare(winsOf(b), winsOf(a));
        });

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            int wins   = u.getSoloWins()   != null ? u.getSoloWins()   : 0;
            int losses = u.getSoloLosses() != null ? u.getSoloLosses() : 0;
            int total  = wins + losses;
            String winRate = total > 0 ? Math.round((double) wins / total * 100) + "%" : "0%";

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("position",        i + 1);
            entry.put("username",        u.getUsername());
            entry.put("riotSummonerName", u.getRiotSummonerName());
            entry.put("profileIconId",   u.getProfileIconId());
            entry.put("rankTier",        tierOf(u));
            entry.put("rankDivision",    divOf(u));
            entry.put("soloWins",        wins);
            entry.put("soloLosses",      losses);
            entry.put("winRate",         winRate);
            result.add(entry);
        }
        return ResponseEntity.ok(result);
    }

    /**
     * Obtiene el tier (liga) de un usuario, con fallback a {@code UNRANKED}.
     *
     * @param u usuario
     * @return tier de ranking
     */
    private String tierOf(User u) { return u.getRankTier() != null ? u.getRankTier() : "UNRANKED"; }

    /**
     * Obtiene la división de un usuario, con fallback a vacío.
     *
     * @param u usuario
     * @return división del ranking (I, II, III, IV o vacío)
     */
    private String divOf(User u)  { return u.getRankDivision() != null ? u.getRankDivision() : ""; }

    /**
     * Obtiene las victorias en soloQ del usuario, con fallback a 0.
     *
     * @param u usuario
     * @return número de victorias
     */
    private int    winsOf(User u) { return u.getSoloWins() != null ? u.getSoloWins() : 0; }
}
