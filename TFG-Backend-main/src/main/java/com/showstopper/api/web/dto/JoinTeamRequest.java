package com.showstopper.api.web.dto;

import com.showstopper.api.domain.model.LanePosition;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
/**
 * DTO de petición para unirse a un equipo en una posición concreta.
 */
public class JoinTeamRequest {
    @NotNull(message = "El teamId es obligatorio")
    /**
     * Id del equipo al que se quiere unir el usuario.
     */
    private Integer teamId;

    @NotNull(message = "La posición es obligatoria")
    /**
     * Posición solicitada dentro del equipo.
     */
    private LanePosition position;
}
