package com.showstopper.api.domain.service;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.core.security.riot.RiotLinkStore;
import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.model.MatchStatus;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentStatus;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.MatchRepository;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.repository.TournamentRepository;
import com.showstopper.api.domain.repository.UserRepository;
import com.showstopper.api.web.dto.riot.RecentMatchDto;
import com.showstopper.api.web.dto.riot.RiotAccountDto;
import com.showstopper.api.web.dto.user.SetPasswordRequestDto;
import com.showstopper.api.web.dto.user.UserProfileDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Operaciones de usuario: autenticación en contexto, perfil, Riot y partidos del jugador.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private static final String SEED_EMAIL_PREFIX = "seed.";
    private static final long RIOT_REFRESH_DELAY_MS = 1_200L;

    private static final String LEGACY_SYNC_RIOT_MSG =
            "Endpoint inseguro. Usa /users/me/riot/link/start y /users/me/riot/link/confirm (verificación por icono).";

    private final RiotApiService riotApiService;
    private final UserRepository userRepository;
    private final RiotLinkStore riotLinkStore;
    private final TeamMemberRepository teamMemberRepository;
    private final TournamentRepository tournamentRepository;
    private final MatchRepository matchRepository;
    private final PasswordEncoder passwordEncoder;

    public User requireAuthenticatedUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new ResourceNotFoundException("Usuario no autenticado");
        }
        return userRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + auth.getName()));
    }

    public void rejectLegacySyncRiotEndpoint() {
        throw new BusinessException(LEGACY_SYNC_RIOT_MSG);
    }

    public List<RecentMatchDto> getRecentMatches(User user, int offset, int count) {
        if (user.getRiotPuuid() == null) {
            return List.of();
        }
        return riotApiService.getRecentMatches(user.getRiotPuuid(), offset, count);
    }

    public List<Map<String, Object>> getUpcomingMatches(User user) {
        Optional<TeamMember> membership = teamMemberRepository.findByUser(user);
        if (membership.isEmpty()) {
            return List.of();
        }

        Integer teamId = membership.get().getTeam().getId();
        List<Tournament> ongoingTournaments = tournamentRepository.findByStatus(TournamentStatus.ONGOING);

        List<Map<String, Object>> result = new ArrayList<>();
        for (Tournament tournament : ongoingTournaments) {
            List<Match> matches = matchRepository.findByTournamentIdOrderByRoundAscPositionAsc(tournament.getId());
            for (Match match : matches) {
                if (match.getStatus() != MatchStatus.PENDING) continue;
                boolean involved = (match.getTeamA() != null && match.getTeamA().getId().equals(teamId))
                        || (match.getTeamB() != null && match.getTeamB().getId().equals(teamId));
                if (!involved) continue;

                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("matchId", match.getId());
                entry.put("tournamentId", tournament.getId());
                entry.put("tournamentName", tournament.getName());
                entry.put("round", match.getRound());
                entry.put("teamAName", match.getTeamA() != null ? match.getTeamA().getName() : "BYE");
                entry.put("teamBName", match.getTeamB() != null ? match.getTeamB().getName() : "BYE");
                result.add(entry);
            }
        }
        return result;
    }

    public Map<String, Object> startRiotLink(User user, String gameName, String tagLine) {
        RiotAccountDto account = riotApiService.getAccount(gameName, tagLine);
        var pending = riotLinkStore.issue(user.getId(), account.getPuuid(), account.getGameName(), account.getTagLine());
        int iconId = pending.requiredProfileIconId();
        return Map.of(
                "message", "Cambia temporalmente tu icono de invocador al icono indicado y pulsa confirmar.",
                "requiredProfileIconId", iconId,
                "expiresAt", pending.expiresAtEpochSeconds(),
                "riotId", pending.gameName() + "#" + pending.tagLine(),
                "iconUrl", riotApiService.profileIconUrl(iconId),
                "ddragonVersion", riotApiService.getLatestDdragonVersion()
        );
    }

    public Map<String, Object> confirmRiotLink(User user) {
        var pending = riotLinkStore.get(user.getId());
        if (pending == null) {
            throw new BusinessException("No hay verificación pendiente o ha expirado. Vuelve a iniciar el link.");
        }

        Map<String, Object> summonerInfo = riotApiService.resolveSummonerProfile(
                pending.puuid(), pending.gameName());
        if (summonerInfo == null) {
            throw new BusinessException("No se pudo consultar tu perfil en Riot para verificar. Inténtalo de nuevo.");
        }
        Object profileIconIdObj = summonerInfo.get("profileIconId");
        int currentIconId = profileIconIdObj instanceof Number ? ((Number) profileIconIdObj).intValue() : -1;
        if (currentIconId != pending.requiredProfileIconId()) {
            throw new BusinessException(
                    "Verificación no completada. Cambia tu icono al ID " + pending.requiredProfileIconId()
                            + " y vuelve a confirmar. Si ya lo cambiaste, espera 1–2 minutos (Riot tarda en actualizar).");
        }

        userRepository.findByRiotPuuid(pending.puuid()).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new BusinessException("Ese Riot ID ya está vinculado a otra cuenta.");
            }
        });

        user.setRiotPuuid(pending.puuid());
        user.setRiotSummonerName(pending.gameName() + "#" + pending.tagLine());
        userRepository.save(user);
        riotLinkStore.clear(user.getId());
        refreshRiotProfileIfLinked(user);
        return Map.of(
                "message", "Cuenta de Riot vinculada correctamente.",
                "riotId", user.getRiotSummonerName()
        );
    }

    public UserProfileDto buildCurrentUserProfile(User user) {
        String rankTier = user.getRankTier() != null ? user.getRankTier() : "UNRANKED";
        String rankDivision = user.getRankDivision() != null ? user.getRankDivision() : "";
        int soloWins = user.getSoloWins() != null ? user.getSoloWins() : 0;
        int soloLosses = user.getSoloLosses() != null ? user.getSoloLosses() : 0;
        int leaguePoints = refreshRiotProfileIfLinked(user);

        if (user.getRankTier() != null) {
            rankTier = user.getRankTier();
            rankDivision = user.getRankDivision() != null ? user.getRankDivision() : "";
            soloWins = user.getSoloWins() != null ? user.getSoloWins() : soloWins;
            soloLosses = user.getSoloLosses() != null ? user.getSoloLosses() : soloLosses;
        }

        int totalGames = soloWins + soloLosses;
        String winRate = totalGames > 0
                ? Math.round((double) soloWins / totalGames * 100) + "%"
                : "0%";

        return UserProfileDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .riotSummonerName(user.getRiotSummonerName())
                .profileIconId(user.getProfileIconId())
                .rankTier(rankTier)
                .rankDivision(rankDivision)
                .leaguePoints(leaguePoints)
                .arenaElo(user.getArenaElo())
                .soloWins(soloWins)
                .soloLosses(soloLosses)
                .winRate(winRate)
                .isAdmin(user.getRole() != null && "ADMIN".equals(user.getRole().name()))
                .discordId(user.getDiscordId())
                .canLoginWithPassword(user.getPasswordSetAt() != null)
                .build();
    }

    /**
     * Establece o cambia la contraseña local (login email). Obligatorio para cuentas creadas solo con Discord OAuth.
     */
    @Transactional
    public Map<String, String> setPassword(User user, SetPasswordRequestDto request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("Las contraseñas no coinciden.");
        }

        boolean hasLocalPassword = user.getPasswordSetAt() != null;
        if (hasLocalPassword) {
            if (request.getCurrentPassword() == null || request.getCurrentPassword().isBlank()) {
                throw new BusinessException("Indica tu contraseña actual para cambiarla.");
            }
            if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new BusinessException("La contraseña actual no es correcta.");
            }
        }

        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPasswordSetAt(LocalDateTime.now());
        userRepository.save(user);

        String message = hasLocalPassword
                ? "Contraseña actualizada correctamente."
                : "Contraseña creada. Ya puedes iniciar sesión con tu email y esta contraseña.";
        return Map.of("message", message);
    }

    /**
     * Actualiza icono, rango y estadísticas de soloQ en BD para usuarios seed (rate limit Riot).
     */
    @Transactional
    public Map<String, Object> refreshSeedPlayersFromRiot() {
        List<User> seeds = userRepository.findByEmailStartingWith(SEED_EMAIL_PREFIX);
        List<Map<String, Object>> players = new ArrayList<>();
        int ok = 0;
        int skipped = 0;

        for (int i = 0; i < seeds.size(); i++) {
            User user = seeds.get(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("email", user.getEmail());
            row.put("riotSummonerName", user.getRiotSummonerName());

            if (user.getRiotPuuid() == null || user.getRiotPuuid().isBlank()) {
                row.put("status", "skipped");
                row.put("message", "Sin riot_puuid");
                players.add(row);
                skipped++;
            } else {
                Integer beforeIcon = user.getProfileIconId();
                String beforeTier = user.getRankTier();
                int lp = refreshRiotProfileIfLinked(user);
                row.put("status", "ok");
                row.put("profileIconId", user.getProfileIconId());
                row.put("profileIconChanged", !java.util.Objects.equals(beforeIcon, user.getProfileIconId()));
                row.put("rankTier", user.getRankTier());
                row.put("rankDivision", user.getRankDivision());
                row.put("soloWins", user.getSoloWins());
                row.put("soloLosses", user.getSoloLosses());
                row.put("leaguePoints", lp);
                row.put("rankChanged", beforeTier != null && !beforeTier.equals(user.getRankTier()));
                players.add(row);
                ok++;
            }

            if (i < seeds.size() - 1) {
                sleepBetweenRiotCalls();
            }
        }

        return Map.of(
                "total", seeds.size(),
                "ok", ok,
                "skipped", skipped,
                "players", players
        );
    }

    private static void sleepBetweenRiotCalls() {
        try {
            Thread.sleep(RIOT_REFRESH_DELAY_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Refresh seed Riot interrumpido");
        }
    }

    public int refreshRiotProfileIfLinked(User user) {
        if (user.getRiotPuuid() == null) {
            return 0;
        }
        int leaguePoints = 0;
        try {
            Map<String, Object> summonerInfo = riotApiService.getSummonerInfo(user.getRiotPuuid());
            if (summonerInfo != null && summonerInfo.containsKey("profileIconId")) {
                user.setProfileIconId((Integer) summonerInfo.get("profileIconId"));
            }

            List<Map<String, Object>> leagues = riotApiService.getLeagueEntriesByPuuid(user.getRiotPuuid());

            if (leagues.isEmpty() && summonerInfo != null) {
                String summonerId = (String) summonerInfo.get("id");
                if (summonerId != null) {
                    leagues = riotApiService.getLeagueEntries(summonerId);
                }
            }

            for (Map<String, Object> league : leagues) {
                if ("RANKED_SOLO_5x5".equals(league.get("queueType"))) {
                    user.setRankTier((String) league.get("tier"));
                    user.setRankDivision((String) league.get("rank"));
                    user.setSoloWins(league.get("wins") != null ? (int) league.get("wins") : user.getSoloWins());
                    user.setSoloLosses(league.get("losses") != null ? (int) league.get("losses") : user.getSoloLosses());
                    leaguePoints = league.get("leaguePoints") != null ? (int) league.get("leaguePoints") : 0;
                    break;
                }
            }
            userRepository.save(user);
            return leaguePoints;
        } catch (Exception e) {
            log.warn("No se pudo refrescar perfil Riot para userId={}: {}", user.getId(), e.getMessage());
            return 0;
        }
    }
}
