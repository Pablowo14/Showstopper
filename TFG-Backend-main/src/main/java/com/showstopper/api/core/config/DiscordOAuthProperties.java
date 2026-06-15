package com.showstopper.api.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "discord.oauth")
public class DiscordOAuthProperties {
    /**
     * Discord Application Client ID.
     */
    private String clientId;

    /**
     * Discord Application Client Secret.
     */
    private String clientSecret;

    /**
     * Redirect URI registered in Discord application (fallback).
     */
    private String redirectUri;

    /**
     * Redirect URI for web (e.g. http://localhost:8085/).
     */
    private String webRedirectUri;

    /**
     * Redirect URI for Expo AuthSession proxy (e.g. https://auth.expo.io/@user/slug).
     */
    private String expoRedirectUri;

    /**
     * Comma-separated OAuth redirect URIs allowed when the client sends {@code redirectUri}
     * (must match entries in the Discord Developer Portal).
     */
    private String allowedRedirectUris;

    /**
     * @return redirect URIs permitted for dynamic web clients (localhost, LAN IP, etc.)
     */
    public List<String> getAllowedRedirectUriList() {
        if (allowedRedirectUris != null && !allowedRedirectUris.isBlank()) {
            return Arrays.stream(allowedRedirectUris.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
        }
        List<String> fallback = new ArrayList<>();
        if (webRedirectUri != null && !webRedirectUri.isBlank()) {
            fallback.add(webRedirectUri.trim());
        }
        if (redirectUri != null && !redirectUri.isBlank()) {
            String trimmed = redirectUri.trim();
            if (!fallback.contains(trimmed)) {
                fallback.add(trimmed);
            }
        }
        return fallback;
    }
}

