package com.showstopper.api.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamDetailDto {
    private Integer id;
    private String name;
    private String tag;
    private String logoUrl;
    private UserLiteDto captain;
    private List<TeamMemberDto> members;
}

