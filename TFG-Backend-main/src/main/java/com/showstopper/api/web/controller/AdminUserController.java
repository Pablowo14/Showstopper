package com.showstopper.api.web.controller;

import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.discord.DiscordUserResolver;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import com.showstopper.api.domain.service.UserService;
import com.showstopper.api.web.dto.admin.AdminUserDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class AdminUserController {

    private final UserRepository userRepository;
    private final UserService userService;
    private final DiscordUserResolver discordUserResolver;

    @PostMapping("/refresh-seed-riot")
    @PreAuthorize("hasRole('ADMIN')")
    /**
     * Refresca icono y ranked de usuarios seed desde Riot (pausa entre llamadas).
     */
    public ResponseEntity<Map<String, Object>> refreshSeedRiotProfiles() {
        return ResponseEntity.ok(userService.refreshSeedPlayersFromRiot());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    /**
     * Lista usuarios para administración.
     *
     * @return lista de usuarios con campos relevantes para el panel admin
     */
    public ResponseEntity<List<AdminUserDto>> list() {
        List<AdminUserDto> users = userRepository.findAll().stream()
                .sorted((a, b) -> {
                    if (a.getCreatedAt() == null && b.getCreatedAt() == null) return 0;
                    if (a.getCreatedAt() == null) return 1;
                    if (b.getCreatedAt() == null) return -1;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                })
                .map(this::toDto)
                .toList();
        return ResponseEntity.ok(users);
    }

    @PatchMapping("/{id}/enabled")
    @PreAuthorize("hasRole('ADMIN')")
    /**
     * Activa o desactiva un usuario.
     *
     * @param id id del usuario a modificar
     * @param body cuerpo con el flag {@code enabled}
     * @return usuario actualizado
     */
    public ResponseEntity<AdminUserDto> setEnabled(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        boolean enabled = Boolean.TRUE.equals(body.get("enabled"));
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        user.setEnabled(enabled);
        User saved = userRepository.save(user);
        return ResponseEntity.ok(toDto(saved));
    }

    /**
     * Convierte entidad {@link User} a DTO para el panel de administración.
     *
     * @param u entidad usuario
     * @return DTO admin
     */
    private AdminUserDto toDto(User u) {
        return AdminUserDto.builder()
                .id(u.getId())
                .username(u.getPublicUsername())
                .email(u.getEmail())
                .role(u.getRole())
                .enabled(u.getEnabled() == null || u.getEnabled())
                .createdAt(u.getCreatedAt())
                .discordId(u.getDiscordId())
                .discordUsername(u.getDiscordUsername())
                .discordDisplayName(resolveDiscordDisplayName(u))
                .riotSummonerName(u.getRiotSummonerName())
                .build();
    }

    private String resolveDiscordDisplayName(User u) {
        if (u.getDiscordUsername() != null && !u.getDiscordUsername().isBlank()) {
            return u.getDiscordUsername();
        }
        if (u.getDiscordId() == null || u.getDiscordId().isBlank()) {
            return null;
        }
        return discordUserResolver.resolveDisplayName(u.getDiscordId())
                .map(name -> persistDiscordUsernameIfMissing(u, name))
                .orElse(fallbackDiscordLabel(u));
    }

    private String persistDiscordUsernameIfMissing(User u, String name) {
        if (u.getDiscordUsername() == null || u.getDiscordUsername().isBlank()) {
            u.setDiscordUsername(name);
            userRepository.save(u);
        }
        return name;
    }

    /** Si la API no responde, mostrar el username de la app (suele coincidir con Discord OAuth). */
    private static String fallbackDiscordLabel(User u) {
        String appUsername = u.getPublicUsername();
        if (appUsername != null && !appUsername.isBlank()) {
            return appUsername;
        }
        return null;
    }
}

