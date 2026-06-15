package com.showstopper.api.domain.service;

import org.springframework.stereotype.Service;

@Service
/**
 * Servicio de ranking.
 *
 * <p>Calcula una puntuación relativa de un equipo a partir de los rangos (tier/división)
 * de sus integrantes.</p>
 */
public class RankingService {
    /**
     * Calcula una puntuación numérica de un equipo usando únicamente `rankTier` y `rankDivision`.
     * Promedia el capitán y hasta 4 miembros distintos (máximo 5 jugadores).
     *
     * @param t equipo del que calcular la puntuación
     * @return puntuación promedio basada en rango visual
     */
    public int getTeamRankScore(com.showstopper.api.domain.model.Team t) {
        if (t == null) return 0;

        java.util.function.Function<com.showstopper.api.domain.model.User, Integer> scoreFromUser = u -> {
            if (u == null) return 0;
            String tier = u.getRankTier();
            String div = u.getRankDivision();

            int tierBase;
            if (tier == null) tierBase = 0; else {
                switch (tier.toUpperCase()) {
                    case "IRON": tierBase = 0; break;
                    case "BRONZE": tierBase = 1; break;
                    case "SILVER": tierBase = 2; break;
                    case "GOLD": tierBase = 3; break;
                    case "PLATINUM": tierBase = 4; break;
                    case "DIAMOND": tierBase = 5; break;
                    case "MASTER": tierBase = 6; break;
                    case "GRANDMASTER": tierBase = 7; break;
                    case "CHALLENGER": tierBase = 8; break;
                    default: tierBase = 0; break;
                }
            }

            int divScore = 0;
            if (div != null) {
                switch (div.toUpperCase()) {
                    case "I": divScore = 3; break;
                    case "II": divScore = 2; break;
                    case "III": divScore = 1; break;
                    case "IV": divScore = 0; break;
                    default:
                        try {
                            int v = Integer.parseInt(div);
                            divScore = Math.max(0, Math.min(3, 4 - v));
                        } catch (Exception e) {
                            divScore = 0;
                        }
                }
            }

            return tierBase * 4 + divScore;
        };

        // captain first, then up to 4 distinct members
        java.util.List<com.showstopper.api.domain.model.User> selected = new java.util.ArrayList<>();
        com.showstopper.api.domain.model.User captain = t.getCaptain();
        if (captain != null) selected.add(captain);

        if (t.getMembers() != null) {
            for (com.showstopper.api.domain.model.TeamMember m : t.getMembers()) {
                if (m == null || m.getUser() == null) continue;
                com.showstopper.api.domain.model.User u = m.getUser();
                if (captain != null && captain.getId() != null && captain.getId().equals(u.getId())) continue;
                selected.add(u);
                if (selected.size() >= 5) break;
            }
        }

        if (selected.isEmpty()) return 0;
        int sum = 0;
        for (com.showstopper.api.domain.model.User u : selected) sum += scoreFromUser.apply(u);
        return sum / selected.size();
    }
}
