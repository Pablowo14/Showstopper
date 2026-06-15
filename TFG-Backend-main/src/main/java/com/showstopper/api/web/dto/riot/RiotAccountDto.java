package com.showstopper.api.web.dto.riot;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class RiotAccountDto {
    private String puuid;

    @JsonProperty("gameName") 
    private String gameName;

    @JsonProperty("tagLine")
    private String tagLine;
}
