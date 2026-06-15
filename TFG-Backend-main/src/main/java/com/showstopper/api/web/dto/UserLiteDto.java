package com.showstopper.api.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserLiteDto {
    private Integer id;
    private String username;
    private String riotSummonerName;
}

