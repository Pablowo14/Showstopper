package com.showstopper.api.discord;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Arranque y apagado del cliente JDA (bot de Discord).
 */
@Component
@RequiredArgsConstructor
public class DiscordBotLifecycle {

    private static final Logger log = LoggerFactory.getLogger(DiscordBotLifecycle.class);
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);

    private final DiscordBotListener discordBotListener;

    @Value("${discord.token}")
    private String token;

    @Value("${discord.enabled:true}")
    private boolean enabled;

    @Getter
    private volatile JDA jda;

    public boolean isEnabled() {
        return enabled;
    }

    @PostConstruct
    public synchronized void start() {
        if (!enabled) {
            log.info("Discord bot deshabilitado por configuración.");
            return;
        }
        if (token == null || token.isEmpty() || token.contains("TU_TOKEN")) {
            log.warn("Discord Token no configurado. El bot no se iniciará.");
            return;
        }
        if (jda != null && jda.getStatus() != JDA.Status.SHUTDOWN) {
            log.warn("Discord bot ya estaba iniciado (status={}), no se reinicia.", jda.getStatus());
            return;
        }
        if (!STARTED.compareAndSet(false, true)) {
            log.warn("Discord bot ya iniciado en este JVM; se evita doble arranque.");
            return;
        }

        try {
            jda = JDABuilder.createDefault(token)
                    .enableIntents(GatewayIntent.GUILD_MEMBERS)
                    .addEventListeners(discordBotListener)
                    .build();
            log.info("Discord Bot iniciado correctamente.");
        } catch (Exception e) {
            STARTED.set(false);
            jda = null;
            log.error("Error al iniciar el bot de Discord", e);
        }
    }

    @PreDestroy
    public synchronized void shutdown() {
        if (jda != null) {
            try {
                jda.shutdownNow();
            } finally {
                jda = null;
                STARTED.set(false);
            }
        }
    }
}
