package com.showstopper.api.web.dto;

import com.showstopper.api.domain.model.LanePosition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
/**
 * DTO de creación de equipo.
 */
public class CreateTeamRequest {
    @NotBlank(message = "El nombre del equipo es obligatorio")
    @Size(min = 3, max = 30, message = "El nombre debe tener entre 3 y 30 caracteres")
    /**
     * Nombre del equipo (único entre equipos activos).
     */
    private String name;

    @NotBlank(message = "El tag del equipo es obligatorio")
    @Size(min = 2, max = 5, message = "El tag debe tener entre 2 y 5 caracteres")
    /**
     * Tag corto del equipo (2-5 caracteres).
     */
    private String tag;

    /**
     * URL opcional del logo del equipo.
     */
    private String logoUrl;

    @NotNull(message = "La posición es obligatoria")
    /**
     * Posición del capitán al crear el equipo.
     */
    private LanePosition position;
}
