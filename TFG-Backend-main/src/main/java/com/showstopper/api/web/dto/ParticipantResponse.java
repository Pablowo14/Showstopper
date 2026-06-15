package com.showstopper.api.web.dto;

import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
/**
 * DTO de respuesta para una inscripción (participant) en un torneo.
 */
public class ParticipantResponse {
    private Integer id;
    private Integer teamId;
    private String teamName;
    private LocalDateTime registeredAt;
}
