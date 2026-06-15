package com.showstopper.api.web.dto;

import com.showstopper.api.domain.model.LanePosition;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
/**
 * DTO de petición para actualizar la posición del usuario en su equipo.
 */
public class UpdatePositionRequest {
    @NotNull(message = "La posición es obligatoria")
    /**
     * Nueva posición solicitada.
     */
    private LanePosition position;
}

