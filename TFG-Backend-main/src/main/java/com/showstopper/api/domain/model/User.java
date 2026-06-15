package com.showstopper.api.domain.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_users_email", columnList = "email"),
    @Index(name = "idx_users_username", columnList = "username"),
    @Index(name = "idx_users_riot_puuid", columnList = "riot_puuid")
})
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String password;

    /** Fecha en que el usuario definió contraseña local (registro o panel). Null si solo Discord OAuth. */
    @Column(name = "password_set_at")
    private java.time.LocalDateTime passwordSetAt;

    @Column(name = "discord_id")
    private String discordId;

    @Column(name = "discord_username")
    private String discordUsername;

    // --- DATOS DE RIOT GAMES ---
    @Column(name = "riot_puuid")
    private String riotPuuid;

    @Column(name = "riot_summoner_name")
    private String riotSummonerName;

    @Column(name = "riot_region")
    private String riotRegion;

    @Column(name = "profile_icon_id")
    private Integer profileIconId;

    // --- RANGO VISUAL DE LOL ---
    @Column(name = "rank_tier")
    private String rankTier;

    @Column(name = "rank_division")
    private String rankDivision;

    // --- ESTADÍSTICAS SHOWSTOPPER ---
    @Column(name = "arena_elo")
    private Integer arenaElo;

    @Column(name = "solo_wins")
    private Integer soloWins;

    @Column(name = "solo_losses")
    private Integer soloLosses;

    // --- SISTEMA ---
    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(name = "enabled")
    private Boolean enabled;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // =================================================================
    // RELACIÓN CON EQUIPOS
    // =================================================================

    @OneToMany(mappedBy = "user")
    private Set<TeamMember> teamMemberships;

    // =================================================================
    // MÉTODOS DE SPRING SECURITY (UserDetails)
    // =================================================================

    @Override
    /**
     * Devuelve los roles/authorities del usuario para Spring Security.
     *
     * @return colección de authorities (ROLE_*)
     */
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    // Usamos el email como identificador principal para el JWT
    @Override
    /**
     * Devuelve el identificador de autenticación para Spring Security.
     * En esta app se usa el email como subject del JWT.
     *
     * @return email de login
     */
    public String getUsername() {
        return email;
    }

    /**
     * Nombre público interno (NO el email de login).
     * Spring Security usa {@link #getUsername()} para el identificador de autenticación (email),
     * pero en la UI queremos mostrar el nombre del usuario.
     */
    public String getPublicUsername() {
        return this.username;
    }

    @Override
    /**
     * Indica si la cuenta ha expirado. No se gestiona expiración de cuenta en la app.
     *
     * @return siempre true
     */
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    /**
     * Indica si la cuenta está bloqueada. No se gestiona bloqueo en la app.
     *
     * @return siempre true
     */
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    /**
     * Indica si las credenciales han expirado. No se gestiona expiración de credenciales en la app.
     *
     * @return siempre true
     */
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    /**
     * Indica si el usuario está habilitado. Por defecto se considera habilitado si el campo es null.
     *
     * @return true si enabled es null o true
     */
    public boolean isEnabled() {
        return enabled == null || enabled;
    }
}
