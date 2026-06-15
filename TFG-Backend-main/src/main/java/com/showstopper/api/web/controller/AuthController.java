package com.showstopper.api.web.controller;

import com.showstopper.api.core.security.AuthService;
import com.showstopper.api.core.security.discord.DiscordOAuthService;
import com.showstopper.api.web.dto.AuthResponse;
import com.showstopper.api.web.dto.auth.LoginRequestDto;
import com.showstopper.api.web.dto.auth.RegisterRequestDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.bind.annotation.CrossOrigin;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
/**
 * Controlador REST de autenticación.
 *
 * <p>Expone endpoints para registro/login tradicional y para el flujo OAuth con Discord.</p>
 */
public class AuthController {

    private final AuthService authService;
    private final DiscordOAuthService discordOAuthService;

    /**
     * Endpoint para registrar un nuevo usuario.
     *
     * @param request datos de registro validados
     * @return mensaje de éxito y código 201
     */
    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody RegisterRequestDto request) {
        authService.register(request);
        return new ResponseEntity<>("Usuario registrado con éxito", HttpStatus.CREATED);
    }

    /**
     * Endpoint para iniciar sesión y obtener un token JWT.
     *
     * @param request credenciales de login
     * @return objeto con el token JWT
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequestDto request) {
        String token = authService.login(request);
        return ResponseEntity.ok(new AuthResponse(token));
    }

    /**
     * Genera la URL de autorización de Discord OAuth para iniciar el flujo de login/registro.
     *
     * @param platform plataforma que inicia el flujo (por ejemplo: {@code web} o {@code expo})
     * @return objeto con {@code url} y {@code state} para el flujo OAuth
     */
    @GetMapping("/discord/url")
    public ResponseEntity<?> discordAuthUrl(
            @RequestParam(defaultValue = "web") String platform,
            @RequestParam(required = false) String redirectUri
    ) {
        var url = discordOAuthService.buildAuthorizationUrl(platform, redirectUri);
        return ResponseEntity.ok(java.util.Map.of(
                "url", url.url(),
                "state", url.state()
        ));
    }

    /**
     * Callback del flujo OAuth de Discord.
     *
     * @param code código temporal devuelto por Discord
     * @param state valor state usado para mitigar CSRF y correlacionar la sesión
     * @return token JWT de la aplicación para la sesión del usuario
     */
    @GetMapping("/discord/callback")
    public ResponseEntity<AuthResponse> discordCallback(
            @RequestParam String code,
            @RequestParam String state
    ) {
        String token = discordOAuthService.exchangeCodeForJwt(code, state);
        return ResponseEntity.ok(new AuthResponse(token));
    }
}
