package com.showstopper.api.core.security.riot;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minimal in-memory store for Riot account link verification using a "profile icon challenge".
 * Suitable for single-instance dev/TFG. For production, persist this in DB.
 */
@Component
public class RiotLinkStore {

    private static final long TTL_SECONDS = 10 * 60; // 10 min
    private static final SecureRandom RNG = new SecureRandom();
    // Pick from a small set of common/free icon ids (stable enough for a challenge)
    private static final int[] ICON_POOL = new int[] { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25 };

    private static final class Entry {
        final long exp;
        final String puuid;
        final String gameName;
        final String tagLine;
        final int requiredProfileIconId;
        Entry(long exp, String puuid, String gameName, String tagLine, int requiredProfileIconId) {
            this.exp = exp;
            this.puuid = puuid;
            this.gameName = gameName;
            this.tagLine = tagLine;
            this.requiredProfileIconId = requiredProfileIconId;
        }
    }

    private final Map<Integer, Entry> pending = new ConcurrentHashMap<>();

    public record PendingLink(String puuid, String gameName, String tagLine, int requiredProfileIconId, long expiresAtEpochSeconds) {}

    /**
     * Emite un reto de verificación para vincular Riot a un usuario.
     *
     * @param userId id del usuario que inicia el link
     * @param puuid puuid obtenido desde Riot Account API
     * @param gameName gameName del Riot ID
     * @param tagLine tagLine del Riot ID
     * @return datos del reto (icono requerido y expiración)
     */
    public PendingLink issue(Integer userId, String puuid, String gameName, String tagLine) {
        cleanup();
        int iconId = ICON_POOL[RNG.nextInt(ICON_POOL.length)];
        long exp = Instant.now().getEpochSecond() + TTL_SECONDS;
        pending.put(userId, new Entry(exp, puuid, gameName, tagLine, iconId));
        return new PendingLink(puuid, gameName, tagLine, iconId, exp);
    }

    /**
     * Obtiene el reto pendiente sin consumirlo.
     *
     * @param userId id del usuario
     * @return reto pendiente o {@code null} si no existe/expiró
     */
    public PendingLink get(Integer userId) {
        cleanup();
        Entry e = pending.get(userId);
        if (e == null) return null;
        if (e.exp < Instant.now().getEpochSecond()) {
            pending.remove(userId);
            return null;
        }
        return new PendingLink(e.puuid, e.gameName, e.tagLine, e.requiredProfileIconId, e.exp);
    }

    /**
     * Consume el reto pendiente (una sola vez).
     *
     * @param userId id del usuario
     * @return reto consumido o {@code null} si no existe/expiró
     */
    public PendingLink consume(Integer userId) {
        cleanup();
        Entry e = pending.remove(userId);
        if (e == null) return null;
        if (e.exp < Instant.now().getEpochSecond()) return null;
        return new PendingLink(e.puuid, e.gameName, e.tagLine, e.requiredProfileIconId, e.exp);
    }

    /**
     * Elimina cualquier reto pendiente del usuario.
     *
     * @param userId id del usuario
     */
    public void clear(Integer userId) {
        pending.remove(userId);
    }

    /**
     * Elimina retos expirados del almacén en memoria.
     */
    private void cleanup() {
        long now = Instant.now().getEpochSecond();
        pending.entrySet().removeIf(e -> e.getValue().exp < now);
    }
}

