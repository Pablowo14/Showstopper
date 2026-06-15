package com.showstopper.api.web.dto;

import lombok.Data;

@Data
/**
 * DTO de petición para reportar un resultado de match.
 */
public class ReportMatchResultRequest {
    /**
     * Marcador del equipo A.
     */
    private Integer scoreA;

    /**
     * Marcador del equipo B.
     */
    private Integer scoreB;

    /**
     * Id del equipo que reporta el resultado (teamA o teamB).
     */
    private Integer reportingTeamId;
}
