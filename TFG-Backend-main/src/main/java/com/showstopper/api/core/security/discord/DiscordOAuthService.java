package com.showstopper.api.core.security.discord;

import com.showstopper.api.core.config.DiscordOAuthProperties;
import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.discord.DiscordDisplayNameFormatter;
import com.showstopper.api.core.security.JwtService;
import com.showstopper.api.domain.model.Role;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiscordOAuthService {

    private final DiscordOAuthProperties props;
    private final DiscordStateStore stateStore;
    private final RestTemplate restTemplate;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public record DiscordAuthUrl(String url, String state) {}

    /**
     * Construye la URL de autorización de Discord (login/registro) y emite un {@code state}.
     *
     * @param platform plataforma que inicia el flujo ({@code web} o {@code expo})
     * @return URL y state para iniciar OAuth
     */
    public DiscordAuthUrl buildAuthorizationUrl(String platform) {
        return buildAuthorizationUrl(platform, null);
    }

    public DiscordAuthUrl buildAuthorizationUrl(String platform, String requestedRedirectUri) {
        if (isBlank(props.getClientId())) {
            throw new BusinessException("Discord OAuth no está configurado (client-id).");
        }
        String redirectUri = resolveRedirectUri(platform, requestedRedirectUri);
        if (isBlank(redirectUri)) {
            throw new BusinessException("Discord OAuth no está configurado (redirect-uri).");
        }

        String state = stateStore.issueState(redirectUri);
        String scope = "identify email";
        String url = "https://discord.com/oauth2/authorize"
                + "?response_type=code"
                + "&client_id=" + enc(props.getClientId())
                + "&scope=" + enc(scope)
                + "&redirect_uri=" + enc(redirectUri)
                + "&state=" + enc(state);
        return new DiscordAuthUrl(url, state);
    }

    /**
     * Builds an OAuth2 authorization URL intended to LINK Discord to an existing authenticated user.
     */
    public DiscordAuthUrl buildLinkAuthorizationUrl(String platform, Integer userId) {
        return buildLinkAuthorizationUrl(platform, userId, null);
    }

    public DiscordAuthUrl buildLinkAuthorizationUrl(String platform, Integer userId, String requestedRedirectUri) {
        if (userId == null) throw new BusinessException("Usuario inválido para link de Discord.");
        if (isBlank(props.getClientId())) {
            throw new BusinessException("Discord OAuth no está configurado (client-id).");
        }
        String redirectUri = resolveRedirectUri(platform, requestedRedirectUri);
        if (isBlank(redirectUri)) {
            throw new BusinessException("Discord OAuth no está configurado (redirect-uri).");
        }

        String state = stateStore.issueStateForUserLink(redirectUri, userId);
        String scope = "identify email";
        String url = "https://discord.com/oauth2/authorize"
                + "?response_type=code"
                + "&client_id=" + enc(props.getClientId())
                + "&scope=" + enc(scope)
                + "&redirect_uri=" + enc(redirectUri)
                + "&state=" + enc(state);
        return new DiscordAuthUrl(url, state);
    }

    @Transactional
    /**
     * Intercambia el {@code code} de Discord por un JWT de la aplicación.
     * Si el usuario no existe, se crea uno nuevo; si existe, se vincula por discordId/email.
     *
     * @param code code OAuth de Discord
     * @param state state emitido al iniciar el flujo
     * @return JWT de la aplicación
     */
    public String exchangeCodeForJwt(String code, String state) {
        if (isBlank(code)) throw new BusinessException("Falta el code de Discord.");
        String redirectUri = stateStore.consumeStateAndGetRedirectUri(state);
        if (isBlank(redirectUri)) throw new BusinessException("State inválido o expirado.");
        if (isBlank(props.getClientId()) || isBlank(props.getClientSecret())) {
            throw new BusinessException("Discord OAuth no está configurado (client-id/secret).");
        }

        String accessToken = exchangeCodeForAccessToken(code, redirectUri);

        Map<String, Object> discordUser = fetchDiscordUser(accessToken);
        String discordId = String.valueOf(discordUser.get("id"));
        String username = (String) discordUser.get("username");
        String email = (String) discordUser.get("email"); // may be null if not granted

        if (isBlank(discordId)) throw new BusinessException("No se pudo obtener el id de Discord.");

        String safeEmail = !isBlank(email)
                ? email
                : ("discord_" + discordId + "@discord.local");
        String baseUsername = !isBlank(username) ? username : ("discord_" + discordId);
        String computedUsername = baseUsername;
        if (userRepository.existsByUsername(computedUsername)) {
            computedUsername = baseUsername + "_" + discordId.substring(Math.max(0, discordId.length() - 4));
        }

        final String finalUsername = computedUsername;

        User user = userRepository.findByDiscordId(discordId)
                .orElseGet(() -> userRepository.findByEmail(safeEmail)
                        .map(existing -> {
                            existing.setDiscordId(discordId);
                            if (isBlank(existing.getUsername())) existing.setUsername(finalUsername);
                            return existing;
                        })
                        .orElseGet(() -> User.builder()
                                .username(finalUsername)
                                .email(safeEmail)
                                .password(passwordEncoder.encode(UUID.randomUUID().toString()))
                                .role(Role.USER)
                                .arenaElo(1000)
                                .soloWins(0)
                                .soloLosses(0)
                                .rankTier("UNRANKED")
                                .rankDivision("")
                                .discordId(discordId)
                                .build()));

        user.setDiscordId(discordId);
        user.setDiscordUsername(DiscordDisplayNameFormatter.format(discordUser));
        if (!isBlank(email) && (user.getEmail() == null || user.getEmail().endsWith("@discord.local"))) {
            user.setEmail(email);
        }
        userRepository.save(user);

        return jwtService.generateToken(user);
    }

    /**
     * Links the Discord account (from OAuth2 flow) to an existing user.
     * Does NOT create/upsert users; it just stores discordId on the provided user.
     */
    @Transactional
    public void linkDiscordToExistingUser(User currentUser, String code, String state) {
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException("Usuario no autenticado.");
        }
        if (isBlank(code)) throw new BusinessException("Falta el code de Discord.");

        var linkState = stateStore.consumeLinkState(state);
        if (linkState == null) throw new BusinessException("State inválido o expirado.");
        if (!currentUser.getId().equals(linkState.userId())) {
            throw new BusinessException("State no corresponde con el usuario actual.");
        }

        if (isBlank(props.getClientId()) || isBlank(props.getClientSecret())) {
            throw new BusinessException("Discord OAuth no está configurado (client-id/secret).");
        }

        String accessToken = exchangeCodeForAccessToken(code, linkState.redirectUri());
        Map<String, Object> discordUser = fetchDiscordUser(accessToken);
        String discordId = String.valueOf(discordUser.get("id"));
        if (isBlank(discordId)) throw new BusinessException("No se pudo obtener el id de Discord.");

        userRepository.findByDiscordId(discordId).ifPresent(existing -> {
            if (!existing.getId().equals(currentUser.getId())) {
                throw new BusinessException("Ese Discord ya está vinculado a otra cuenta.");
            }
        });

        currentUser.setDiscordId(discordId);
        currentUser.setDiscordUsername(DiscordDisplayNameFormatter.format(discordUser));
        userRepository.save(currentUser);
    }

    /**
     * Intercambia el {@code code} OAuth por un {@code access_token} de Discord.
     *
     * @param code code OAuth
     * @param redirectUri redirect URI usado en el flujo
     * @return access token
     */
    private String exchangeCodeForAccessToken(String code, String redirectUri) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("client_id", props.getClientId());
        body.add("client_secret", props.getClientSecret());
        body.add("grant_type", "authorization_code");
        body.add("code", code);
        body.add("redirect_uri", redirectUri);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                "https://discord.com/api/oauth2/token",
                HttpMethod.POST,
                request,
                new ParameterizedTypeReference<>() {}
        );

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new BusinessException("No se pudo intercambiar el code por token de Discord.");
        }
        Object token = response.getBody().get("access_token");
        if (token == null) throw new BusinessException("Discord no devolvió access_token.");
        return token.toString();
    }

    /**
     * Obtiene el perfil del usuario autenticado en Discord (/users/@me).
     *
     * @param accessToken access token OAuth
     * @return mapa con datos del usuario de Discord
     */
    private Map<String, Object> fetchDiscordUser(String accessToken) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON));
        HttpEntity<Void> req = new HttpEntity<>(headers);
        ResponseEntity<Map<String, Object>> res = restTemplate.exchange(
                "https://discord.com/api/users/@me",
                HttpMethod.GET,
                req,
                new ParameterizedTypeReference<>() {}
        );
        if (!res.getStatusCode().is2xxSuccessful() || res.getBody() == null) {
            throw new BusinessException("No se pudo obtener el perfil de Discord.");
        }
        return res.getBody();
    }

    /**
     * URL-encode para parámetros de query OAuth.
     *
     * @param s texto
     * @return texto codificado
     */
    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /**
     * Comprueba si una cadena es null o blank.
     *
     * @param s cadena
     * @return true si null/blank
     */
    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /**
     * Resuelve el redirectUri: el cliente web puede enviar el origen actual; debe estar en la lista permitida.
     *
     * @param platform plataforma solicitada
     * @param requestedRedirectUri redirect opcional desde el frontend ({@code origin}/)
     * @return redirect URI configurado
     */
    private String resolveRedirectUri(String platform, String requestedRedirectUri) {
        if (!isBlank(requestedRedirectUri)) {
            String normalized = normalizeRedirectUri(requestedRedirectUri);
            if (!isAllowedRedirectUri(normalized)) {
                throw new BusinessException("Redirect URI no permitido.");
            }
            return normalized;
        }
        if ("expo".equalsIgnoreCase(platform) && !isBlank(props.getExpoRedirectUri())) {
            return normalizeRedirectUri(props.getExpoRedirectUri());
        }
        if ("web".equalsIgnoreCase(platform) && !isBlank(props.getWebRedirectUri())) {
            return normalizeRedirectUri(props.getWebRedirectUri());
        }
        if (!isBlank(props.getRedirectUri())) {
            return normalizeRedirectUri(props.getRedirectUri());
        }
        return null;
    }

    private boolean isAllowedRedirectUri(String normalizedUri) {
        return props.getAllowedRedirectUriList().stream()
                .map(this::normalizeRedirectUri)
                .anyMatch(allowed -> allowed.equalsIgnoreCase(normalizedUri));
    }

    /**
     * Normaliza al origen con barra final ({@code http://host:port/}) para un único callback en la SPA.
     */
    private String normalizeRedirectUri(String uri) {
        try {
            URI parsed = URI.create(uri.trim());
            if (parsed.getScheme() == null || parsed.getHost() == null) {
                throw new IllegalArgumentException("invalid redirect");
            }
            StringBuilder normalized = new StringBuilder();
            normalized.append(parsed.getScheme()).append("://").append(parsed.getHost());
            if (parsed.getPort() > 0) {
                normalized.append(':').append(parsed.getPort());
            }
            normalized.append('/');
            return normalized.toString();
        } catch (Exception ignored) {
            String trimmed = uri.trim();
            return trimmed.endsWith("/") ? trimmed : trimmed + "/";
        }
    }
}

