package com.showstopper.api.web.dto;

import com.showstopper.api.domain.model.TournamentFormat;
import com.showstopper.api.domain.model.TournamentStatus;
import lombok.*;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TournamentResponse {
    private Integer id;
    private String name;
    private String description;
    private LocalDateTime startDate;
    private Integer maxTeams;
    private String prizePool;
    private TournamentStatus status;
    private TournamentFormat format;
}
