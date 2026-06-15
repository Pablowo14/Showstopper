package com.showstopper.api.discord;

import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.JDA;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resuelve el nombre visible de Discord por snowflake (JDA o REST con token de bot).
 */
@Service
@RequiredArgsConstructor
public class DiscordUserResolver {

    private static final Logger log = LoggerFactory.getLogger(DiscordUserResolver.class);

    private final RestTemplate restTemplate;
    private final DiscordBotLifecycle discordBotLifecycle;
    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    @Value("${discord.token:}")
    private String botToken;

    @Value("${discord.enabled:true}")
    private boolean discordEnabled;

    /**
     * @param discordId snowflake de Discord
     * @return nombre formateado si se puede obtener
     */
    public Optional<String> resolveDisplayName(String discordId) {
        if (!discordEnabled || discordId == null || discordId.isBlank()) {
            return Optional.empty();
        }
        String cached = cache.get(discordId);
        if (cached != null) {
            return cached.isEmpty() ? Optional.empty() : Optional.of(cached);
        }

        String resolved = resolveViaJda(discordId);
        if (resolved == null) {
            resolved = resolveViaRestApi(discordId);
        }

        cache.put(discordId, resolved == null ? "" : resolved);
        if (resolved == null) {
            log.debug("No se pudo resolver nombre de Discord para id={}", discordId);
        }
        return resolved == null ? Optional.empty() : Optional.of(resolved);
    }

    private String resolveViaJda(String discordId) {
        JDA jda = discordBotLifecycle.getJda();
        if (jda == null) {
            return null;
        }
        try {
            net.dv8tion.jda.api.entities.User user = jda.retrieveUserById(discordId).complete();
            return DiscordDisplayNameFormatter.format(user);
        } catch (Exception e) {
            log.trace("JDA no resolvió usuario Discord {}: {}", discordId, e.getMessage());
            return null;
        }
    }

    private String resolveViaRestApi(String discordId) {
        if (botToken == null || botToken.isBlank()) {
            return null;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bot " + botToken.trim());
            headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON));
            HttpEntity<Void> req = new HttpEntity<>(headers);
            ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                    "https://discord.com/api/v10/users/" + discordId,
                    HttpMethod.GET,
                    req,
                    new ParameterizedTypeReference<>() {}
            );
            if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
                return null;
            }
            return DiscordDisplayNameFormatter.format(res.getBody());
        } catch (Exception e) {
            log.trace("REST Discord no resolvió usuario {}: {}", discordId, e.getMessage());
            return null;
        }
    }
}
