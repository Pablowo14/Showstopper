package com.showstopper.api.web.dto;

import com.showstopper.api.domain.model.TournamentFormat;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
/**
 * DTO de creación de torneo.
 */
public class CreateTournamentRequest {
    @NotBlank(message = "El nombre del torneo es obligatorio")
    /**
     * Nombre del torneo.
     */
    private String name;

    /**
     * Descripción opcional del torneo.
     */
    private String description;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @Future(message = "La fecha de inicio debe ser en el futuro")
    /**
     * Fecha/hora de inicio del torneo.
     */
    private LocalDateTime startDate;

    @NotNull(message = "El formato es obligatorio")
    /**
     * Formato del torneo.
     */
    private TournamentFormat format;

    @NotNull(message = "El número máximo de equipos es obligatorio")
    @Min(value = 2, message = "Debe haber al menos 2 equipos")
    /**
     * Número máximo de equipos participantes.
     */
    private Integer maxTeams;

    /**
     * Premio opcional (texto libre).
     */
    private String prizePool;
}
