package com.showstopper.api.web.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
/**
 * DTO de petición para inscribir un equipo en un torneo.
 */
public class RegisterParticipantRequest {
    @NotNull
    /**
     * Id del equipo a inscribir.
     */
    private Integer teamId;
}
