package com.showstopper.api.web.dto.admin;

import com.showstopper.api.domain.model.Role;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AdminUserDto {
    private Integer id;
    private String username;
    private String email;
    private Role role;
    private Boolean enabled;
    private LocalDateTime createdAt;
    private String discordId;
    /** Nombre guardado en BD al vincular Discord. */
    private String discordUsername;
    /** Nombre visible en Discord (username o username#discriminator). */
    private String discordDisplayName;
    private String riotSummonerName;
}

