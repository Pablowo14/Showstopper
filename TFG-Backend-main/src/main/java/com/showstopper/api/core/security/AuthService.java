package com.showstopper.api.core.security;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.domain.service.RiotApiService;

import com.showstopper.api.web.dto.auth.LoginRequestDto;
import com.showstopper.api.web.dto.auth.RegisterRequestDto;
import com.showstopper.api.web.dto.riot.RiotAccountDto;
import com.showstopper.api.domain.model.Role;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
/**
 * Servicio de autenticación y registro.
 *
 * <p>Centraliza el alta de usuarios (incluyendo vinculación inicial con Riot)
 * y el proceso de login basado en Spring Security + JWT.</p>
 */
public class AuthService {

    private final UserRepository userRepository;
    private final RiotApiService riotApiService;
    private final PasswordEncoder passwordEncoder;

    /**
     * Servicio responsable de emitir tokens JWT para usuarios autenticados.
     */
    private final JwtService jwtService;

    /**
     * {@link AuthenticationManager} de Spring Security para validar credenciales.
     */
    private final AuthenticationManager authenticationManager;

    /**
     * Registra un nuevo usuario en el sistema y recupera datos desde Riot.
     *
     * @param request datos de registro (incluye nombre en Riot)
     */
    public void register(RegisterRequestDto request) {
        // 1. Validaciones
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException("El nombre de usuario '" + request.getUsername() + "' ya está en uso");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException("El email '" + request.getEmail() + "' ya está registrado");
        }

        // 2. Preguntar a Riot
        RiotAccountDto riotAccount = riotApiService.getAccount(
                request.getRiotGameName(),
                request.getRiotTagLine());

        // 3. Crear el usuario
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .passwordSetAt(LocalDateTime.now())
                .enabled(true)
                // Datos de Riot
                .riotPuuid(riotAccount.getPuuid())
                .riotSummonerName(riotAccount.getGameName() + "#" + riotAccount.getTagLine())
                .riotRegion("EUW")
                // Valores iniciales
                .arenaElo(1000)
                .soloWins(0)
                .soloLosses(0)
                .rankTier("UNRANKED")
                .rankDivision("")
                // Rol
                .role(Role.USER)
                .build();

        // 4. Guardar
        userRepository.save(user);
    }

    /**
     * Autentica a un usuario y devuelve un token JWT.
     *
     * @param request credenciales de acceso (email y password)
     * @return token JWT para el usuario autenticado
     */
    public String login(LoginRequestDto request) {
        var user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (user.getPasswordSetAt() == null) {
            throw new BusinessException(
                    "Esta cuenta se creó con Discord. Inicia sesión con Discord o establece una contraseña en tu perfil (Dashboard).");
        }

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()));

        return jwtService.generateToken(user);
    }
}
