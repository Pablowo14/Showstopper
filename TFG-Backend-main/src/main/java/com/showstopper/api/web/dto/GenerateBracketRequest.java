package com.showstopper.api.web.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
/**
 * DTO de petición para generar un bracket.
 */
public class GenerateBracketRequest {
    /**
     * Si es true, siembra el bracket usando el ranking interno (mejores vs peores).
     */
    @Builder.Default
    private boolean seedByRanking = false;
}
