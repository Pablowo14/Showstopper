package com.showstopper.api.web.dto;

import com.showstopper.api.domain.model.LanePosition;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamMemberDto {
    private Integer id;
    private LanePosition position;
    private LocalDateTime joinedAt;
    private UserLiteDto user;
}

