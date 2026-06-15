package com.showstopper.api.core.security.discord;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal in-memory state store for OAuth2 state validation.
 * Suitable for single-instance dev. For production, replace with persistent store.
 */
@Component
public class DiscordStateStore {

    private static final long TTL_SECONDS = 10 * 60; // 10 min

    private static final class Entry {
        final long exp;
        final String redirectUri;
        final Integer userId; // optional: used when linking to an existing user
        Entry(long exp, String redirectUri, Integer userId) {
            this.exp = exp;
            this.redirectUri = redirectUri;
            this.userId = userId;
        }
    }

    private final Map<String, Entry> states = new ConcurrentHashMap<>();

    /**
     * Emite un {@code state} para un flujo OAuth estándar (login/registro) y lo asocia al redirectUri.
     *
     * @param redirectUri redirect URI usado en el flujo OAuth
     * @return state aleatorio (UUID)
     */
    public String issueState(String redirectUri) {
        cleanup();
        String state = UUID.randomUUID().toString();
        states.put(state, new Entry(Instant.now().getEpochSecond() + TTL_SECONDS, redirectUri, null));
        return state;
    }

    /**
     * Consume un {@code state} y devuelve el redirectUri asociado (si existe y no ha expirado).
     *
     * @param state state recibido en el callback OAuth
     * @return redirectUri o {@code null} si es inválido/expirado
     */
    public String consumeStateAndGetRedirectUri(String state) {
        cleanup();
        Entry entry = states.remove(state);
        if (entry == null) return null;
        if (entry.exp < Instant.now().getEpochSecond()) return null;
        return entry.redirectUri;
    }

    /**
     * Emite un {@code state} para un flujo OAuth de vinculación (link) a un usuario existente.
     *
     * @param redirectUri redirect URI usado en el flujo OAuth
     * @param userId id del usuario que solicita el link
     * @return state aleatorio (UUID)
     */
    public String issueStateForUserLink(String redirectUri, Integer userId) {
        cleanup();
        String state = UUID.randomUUID().toString();
        states.put(state, new Entry(Instant.now().getEpochSecond() + TTL_SECONDS, redirectUri, userId));
        return state;
    }

    public record LinkState(Integer userId, String redirectUri) {}

    /**
     * Consume un {@code state} de link y devuelve el usuario objetivo y el redirectUri.
     *
     * @param state state recibido en el callback OAuth
     * @return {@link LinkState} o {@code null} si es inválido/expirado o no corresponde a link
     */
    public LinkState consumeLinkState(String state) {
        cleanup();
        Entry entry = states.remove(state);
        if (entry == null) return null;
        if (entry.exp < Instant.now().getEpochSecond()) return null;
        if (entry.userId == null) return null;
        return new LinkState(entry.userId, entry.redirectUri);
    }

    /**
     * Elimina estados expirados del almacén en memoria.
     */
    private void cleanup() {
        long now = Instant.now().getEpochSecond();
        states.entrySet().removeIf(e -> e.getValue().exp < now);
    }
}

