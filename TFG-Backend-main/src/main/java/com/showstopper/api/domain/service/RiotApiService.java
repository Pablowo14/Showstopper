package com.showstopper.api.domain.service;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ExternalServiceException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.web.dto.riot.RecentMatchDto;
import com.showstopper.api.web.dto.riot.RiotAccountDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
/**
 * Servicio de integración con la API pública de Riot Games.
 *
 * <p>Encapsula llamadas HTTP a los endpoints de Account/Summoner/League/Match y
 * construye DTOs simplificados para consumo por la aplicación.</p>
 *
 * <p>Las operaciones <strong>STRICT</strong> propagan {@link ResourceNotFoundException} o
 * {@link ExternalServiceException}; las <strong>LENIENT</strong> devuelven {@code null} o colecciones vacías.</p>
 */
public class RiotApiService {

    private enum RiotFailureMode { LENIENT, STRICT }

    @Value("${riot.api-key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    /** Caché en memoria: los detalles de una partida no cambian nunca. */
    private final ConcurrentHashMap<String, RecentMatchDto> matchCache = new ConcurrentHashMap<>();

    private volatile String cachedDdragonVersion = "14.24.1";

    private final String ACCOUNT_API_URL       = "https://europe.api.riotgames.com/riot/account/v1/accounts/by-riot-id";
    private final String SUMMONER_API_URL       = "https://euw1.api.riotgames.com/lol/summoner/v4/summoners/by-puuid";
    private final String LEAGUE_API_URL         = "https://euw1.api.riotgames.com/lol/league/v4/entries/by-summoner";
    private final String LEAGUE_BY_PUUID_URL    = "https://euw1.api.riotgames.com/lol/league/v4/entries/by-puuid";
    private final String THIRD_PARTY_CODE_URL  = "https://euw1.api.riotgames.com/lol/platform/v4/third-party-code/by-summoner";
    private final String MATCH_IDS_URL          = "https://europe.api.riotgames.com/lol/match/v5/matches/by-puuid";
    private final String MATCH_DETAIL_URL       = "https://europe.api.riotgames.com/lol/match/v5/matches";

    /**
     * Obtiene datos de invocador por nombre (endpoint alternativo para recuperar icono/nivel).
     */
    public Map<String, Object> getSummonerBySummonerName(String summonerName) {
        URI uri = UriComponentsBuilder
                .fromUriString("https://euw1.api.riotgames.com/lol/summoner/v4/summoners/by-name/{summonerName}")
                .buildAndExpand(summonerName)
                .encode()
                .toUri();
        return riotGetMap(uri, "summoner-by-name", RiotFailureMode.LENIENT);
    }

    /**
     * Obtiene una cuenta de Riot (Account-V1) a partir del Riot ID.
     *
     * @throws ResourceNotFoundException si el jugador no existe en Riot
     * @throws ExternalServiceException si Riot no está disponible
     */
    public RiotAccountDto getAccount(String gameName, String tagLine) {
        URI uri = UriComponentsBuilder
                .fromUriString(ACCOUNT_API_URL + "/{gameName}/{tagLine}")
                .buildAndExpand(gameName, tagLine)
                .encode()
                .toUri();

        log.debug("Riot Account request for {}#{}", gameName, tagLine);
        RiotAccountDto account = riotGet(uri, RiotAccountDto.class, "account", RiotFailureMode.STRICT);
        if (account == null || account.getPuuid() == null || account.getPuuid().isBlank()) {
            throw new ResourceNotFoundException("Jugador no encontrado en Riot Games");
        }
        return account;
    }

    /**
     * Obtiene información de invocador (Summoner-V4) a partir de un PUUID.
     */
    public Map<String, Object> getSummonerInfo(String puuid) {
        URI uri = UriComponentsBuilder
                .fromUriString(SUMMONER_API_URL + "/{puuid}")
                .buildAndExpand(puuid)
                .encode()
                .toUri();
        return riotGetMap(uri, "summoner-by-puuid", RiotFailureMode.LENIENT);
    }

    /**
     * Perfil de invocador para verificación (icono): PUUID primero, fallback por gameName.
     */
    public Map<String, Object> resolveSummonerProfile(String puuid, String gameName) {
        Map<String, Object> byPuuid = getSummonerInfo(puuid);
        if (byPuuid != null && byPuuid.containsKey("profileIconId")) {
            return byPuuid;
        }
        if (gameName != null && !gameName.isBlank()) {
            Map<String, Object> byName = getSummonerBySummonerName(gameName.trim());
            if (byName != null && byName.containsKey("profileIconId")) {
                return byName;
            }
        }
        return byPuuid != null ? byPuuid : null;
    }

    /**
     * URL del icono de perfil en Data Dragon (versión reciente en caché).
     */
    public String profileIconUrl(int profileIconId) {
        return "https://ddragon.leagueoflegends.com/cdn/" + getLatestDdragonVersion()
                + "/img/profileicon/" + profileIconId + ".png";
    }

    /**
     * Primera entrada de versions.json de Data Dragon (p. ej. {@code 15.10.1}).
     */
    public String getLatestDdragonVersion() {
        try {
            @SuppressWarnings("unchecked")
            List<String> versions = restTemplate.getForObject(
                    "https://ddragon.leagueoflegends.com/api/versions.json",
                    List.class
            );
            if (versions != null && !versions.isEmpty()) {
                cachedDdragonVersion = versions.get(0);
            }
        } catch (RestClientException e) {
            log.debug("No se pudo obtener versión Data Dragon: {}", e.getMessage());
        }
        return cachedDdragonVersion;
    }

    public String getSummonerId(String puuid) {
        Map<String, Object> info = getSummonerInfo(puuid);
        return info != null ? (String) info.get("id") : null;
    }

    /**
     * Devuelve el Third Party Code configurado en el cliente de LoL para el summonerId.
     */
    public String getThirdPartyCode(String summonerId) {
        URI uri = UriComponentsBuilder
                .fromUriString(THIRD_PARTY_CODE_URL + "/{summonerId}")
                .queryParam("api_key", apiKey)
                .buildAndExpand(summonerId)
                .encode()
                .toUri();
        String code = riotGet(uri, String.class, "third-party-code", RiotFailureMode.LENIENT);
        return code != null ? code.trim() : null;
    }

    public List<Map<String, Object>> getLeagueEntriesByPuuid(String puuid) {
        URI uri = UriComponentsBuilder
                .fromUriString(LEAGUE_BY_PUUID_URL + "/{puuid}")
                .queryParam("api_key", apiKey)
                .buildAndExpand(puuid)
                .encode()
                .toUri();
        return riotGetList(uri, "league-by-puuid", RiotFailureMode.LENIENT);
    }

    public List<String> getMatchIds(String puuid, int offset, int count) {
        URI uri = UriComponentsBuilder
                .fromUriString(MATCH_IDS_URL + "/{puuid}/ids")
                .queryParam("start", offset)
                .queryParam("count", count)
                .queryParam("type", "ranked")
                .queryParam("api_key", apiKey)
                .buildAndExpand(puuid)
                .encode()
                .toUri();
        return riotGetStringList(uri, "match-ids-ranked", RiotFailureMode.LENIENT);
    }

    @SuppressWarnings("unchecked")
    public RecentMatchDto getMatchDetails(String matchId, String puuid) {
        String cacheKey = matchId + ":" + puuid;
        RecentMatchDto cached = matchCache.get(cacheKey);
        if (cached != null) return cached;

        URI uri = UriComponentsBuilder
                .fromUriString(MATCH_DETAIL_URL + "/{matchId}")
                .queryParam("api_key", apiKey)
                .buildAndExpand(matchId)
                .encode()
                .toUri();

        Map<String, Object> response = riotGetMap(uri, "match-detail-" + matchId, RiotFailureMode.LENIENT);
        if (response == null) return null;

        Map<String, Object> info = (Map<String, Object>) response.get("info");
        if (info == null) return null;

        List<Map<String, Object>> participants = (List<Map<String, Object>>) info.get("participants");
        if (participants == null) return null;

        Map<String, Object> me = participants.stream()
                .filter(p -> puuid.equals(p.get("puuid")))
                .findFirst()
                .orElse(null);

        if (me == null) return null;

        int cs = num(me, "totalMinionsKilled") + num(me, "neutralMinionsKilled");

        long duration = info.get("gameDuration") instanceof Number
                ? ((Number) info.get("gameDuration")).longValue() : 0L;
        long creation = info.get("gameCreation") instanceof Number
                ? ((Number) info.get("gameCreation")).longValue() : 0L;

        int kills   = num(me, "kills");
        int deaths  = num(me, "deaths");
        int assists = num(me, "assists");
        double kda  = Math.round((kills + assists) / (double) Math.max(deaths, 1) * 100) / 100.0;

        List<Integer> items = new ArrayList<>();
        for (int i = 0; i <= 6; i++) {
            Object v = me.get("item" + i);
            items.add(v instanceof Number ? ((Number) v).intValue() : 0);
        }

        RecentMatchDto result = RecentMatchDto.builder()
                .matchId(matchId)
                .championName((String) me.get("championName"))
                .champLevel(num(me, "champLevel"))
                .kills(kills)
                .deaths(deaths)
                .assists(assists)
                .win(Boolean.TRUE.equals(me.get("win")))
                .cs(cs)
                .gameDuration(duration)
                .gameMode((String) info.get("gameMode"))
                .gameCreation(creation)
                .teamPosition((String) me.getOrDefault("teamPosition", ""))
                .items(items)
                .summoner1Id(num(me, "summoner1Id"))
                .summoner2Id(num(me, "summoner2Id"))
                .visionScore(num(me, "visionScore"))
                .goldEarned(num(me, "goldEarned"))
                .kdaRatio(kda)
                .build();

        matchCache.put(cacheKey, result);
        return result;
    }

    private static int num(Map<String, Object> map, String key) {
        Object v = map.get(key);
        return v instanceof Number ? ((Number) v).intValue() : 0;
    }

    /**
     * Partidas recientes ranked; si Riot falla devuelve lista vacía o parcial (modo lenient).
     */
    public List<RecentMatchDto> getRecentMatches(String puuid, int offset, int count) {
        List<String> ids = getMatchIds(puuid, offset, count);
        List<RecentMatchDto> result = new ArrayList<>();
        for (String id : ids) {
            RecentMatchDto dto = getMatchDetails(id, puuid);
            if (dto != null) result.add(dto);
        }
        return result;
    }

    public List<String> getAllRecentMatchIds(String puuid, int count) {
        URI uri = UriComponentsBuilder
                .fromUriString(MATCH_IDS_URL + "/{puuid}/ids")
                .queryParam("start", 0)
                .queryParam("count", count)
                .queryParam("api_key", apiKey)
                .buildAndExpand(puuid)
                .encode()
                .toUri();
        return riotGetStringList(uri, "match-ids-all", RiotFailureMode.LENIENT);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> getMatchParticipantsSummary(String matchId) {
        URI uri = UriComponentsBuilder
                .fromUriString(MATCH_DETAIL_URL + "/{matchId}")
                .queryParam("api_key", apiKey)
                .buildAndExpand(matchId)
                .encode()
                .toUri();

        Map<String, Object> response = riotGetMap(uri, "match-participants-" + matchId, RiotFailureMode.LENIENT);
        if (response == null) return List.of();

        Map<String, Object> info = (Map<String, Object>) response.get("info");
        if (info == null) return List.of();
        List<Map<String, Object>> participants = (List<Map<String, Object>>) info.get("participants");
        if (participants == null) return List.of();

        List<Map<String, Object>> summary = new ArrayList<>();
        for (Map<String, Object> p : participants) {
            Map<String, Object> entry = new java.util.HashMap<>();
            entry.put("puuid",  p.get("puuid"));
            entry.put("win",    p.get("win"));
            entry.put("teamId", p.get("teamId"));
            summary.add(entry);
        }
        return summary;
    }

    public Map<String, Object> findTournamentMatch(List<String> puuidsA, List<String> puuidsB, int maxSearch) {
        if (puuidsA.isEmpty() || puuidsB.isEmpty()) return null;

        String anchorPuuid = puuidsA.get(0);
        List<String> recentIds = getAllRecentMatchIds(anchorPuuid, maxSearch);

        for (String matchId : recentIds) {
            List<Map<String, Object>> participants = getMatchParticipantsSummary(matchId);
            if (participants.isEmpty()) continue;

            Integer teamIdA = null;
            boolean winA    = false;
            boolean teamBFound = false;
            boolean wrongSide  = false;

            for (Map<String, Object> p : participants) {
                String puuid  = (String) p.get("puuid");
                boolean win   = Boolean.TRUE.equals(p.get("win"));
                int teamId    = p.get("teamId") instanceof Number ? ((Number) p.get("teamId")).intValue() : -1;

                if (puuidsA.contains(puuid)) {
                    if (teamIdA == null) { teamIdA = teamId; winA = win; }
                    else if (teamIdA != teamId) { wrongSide = true; break; }
                }
                if (puuidsB.contains(puuid)) {
                    if (teamIdA != null && teamIdA == teamId) { wrongSide = true; break; }
                    teamBFound = true;
                }
            }

            if (wrongSide || teamIdA == null || !teamBFound) continue;

            Map<String, Object> result = new java.util.HashMap<>();
            result.put("winnerSide",  winA ? "A" : "B");
            result.put("riotMatchId", matchId);
            log.debug("Tournament match found: {} winner {}", matchId, result.get("winnerSide"));
            return result;
        }

        log.debug("No tournament match found in last {} games", maxSearch);
        return null;
    }

    public List<Map<String, Object>> getLeagueEntries(String summonerId) {
        URI uri = UriComponentsBuilder
                .fromUriString(LEAGUE_API_URL + "/{summonerId}")
                .queryParam("api_key", apiKey)
                .buildAndExpand(summonerId)
                .encode()
                .toUri();
        return riotGetList(uri, "league-by-summonerId", RiotFailureMode.LENIENT);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> riotGetMap(URI uri, String operation, RiotFailureMode mode) {
        return riotGet(uri, Map.class, operation, mode);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> riotGetList(URI uri, String operation, RiotFailureMode mode) {
        try {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> response = restTemplate.exchange(
                    uri, HttpMethod.GET, riotRequestEntity(), List.class
            ).getBody();
            return response != null ? response : List.of();
        } catch (HttpClientErrorException.NotFound e) {
            if (mode == RiotFailureMode.STRICT) {
                throw new ResourceNotFoundException("Jugador no encontrado en Riot Games");
            }
            log.debug("Riot {}: not found", operation);
            return List.of();
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw rateLimitException();
        } catch (RestClientException e) {
            if (mode == RiotFailureMode.STRICT) {
                throw new ExternalServiceException("No se pudo contactar con Riot Games. Inténtalo más tarde.", e);
            }
            log.warn("Riot {} failed: {}", operation, e.getMessage());
            return List.of();
        }
    }

    private List<String> riotGetStringList(URI uri, String operation, RiotFailureMode mode) {
        try {
            List<String> ids = restTemplate.exchange(
                    uri,
                    HttpMethod.GET,
                    riotRequestEntity(),
                    new ParameterizedTypeReference<List<String>>() {}
            ).getBody();
            return ids != null ? ids : List.of();
        } catch (HttpClientErrorException.NotFound e) {
            return handleNotFoundList(mode, operation);
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw rateLimitException();
        } catch (RestClientException e) {
            return handleRestErrorList(mode, operation, e);
        }
    }

    private HttpEntity<Void> riotRequestEntity() {
        HttpHeaders headers = new HttpHeaders();
        if (apiKey != null && !apiKey.isBlank()) {
            headers.set("X-Riot-Token", apiKey);
        }
        return new HttpEntity<>(headers);
    }

    private <T> T riotGet(URI uri, Class<T> responseType, String operation, RiotFailureMode mode) {
        try {
            return restTemplate.exchange(uri, HttpMethod.GET, riotRequestEntity(), responseType).getBody();
        } catch (HttpClientErrorException.NotFound e) {
            return handleNotFound(mode, operation);
        } catch (HttpClientErrorException.TooManyRequests e) {
            throw rateLimitException();
        } catch (RestClientException e) {
            return handleRestError(mode, operation, e);
        }
    }

    private <T> T handleNotFound(RiotFailureMode mode, String operation) {
        if (mode == RiotFailureMode.STRICT) {
            throw new ResourceNotFoundException("Jugador no encontrado en Riot Games");
        }
        log.debug("Riot {}: not found", operation);
        return null;
    }

    private List<String> handleNotFoundList(RiotFailureMode mode, String operation) {
        if (mode == RiotFailureMode.STRICT) {
            throw new ResourceNotFoundException("Jugador no encontrado en Riot Games");
        }
        log.debug("Riot {}: not found", operation);
        return List.of();
    }

    private <T> T handleRestError(RiotFailureMode mode, String operation, RestClientException e) {
        if (mode == RiotFailureMode.STRICT) {
            throw new ExternalServiceException("No se pudo contactar con Riot Games. Inténtalo más tarde.", e);
        }
        log.warn("Riot {} failed: {}", operation, e.getMessage());
        return null;
    }

    private List<String> handleRestErrorList(RiotFailureMode mode, String operation, RestClientException e) {
        if (mode == RiotFailureMode.STRICT) {
            throw new ExternalServiceException("No se pudo contactar con Riot Games. Inténtalo más tarde.", e);
        }
        log.warn("Riot {} failed: {}", operation, e.getMessage());
        return List.of();
    }

    private BusinessException rateLimitException() {
        return new BusinessException("Demasiadas peticiones a Riot Games. Espera un momento e inténtalo de nuevo.");
    }
}
