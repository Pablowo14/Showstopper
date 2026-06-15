package com.showstopper.api.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamSummaryDto {
    private Integer id;
    private String name;
    private String tag;
    private Integer memberCount;
    private String captainUsername;
}

