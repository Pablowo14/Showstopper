package com.showstopper.api.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.service.MatchService;
import com.showstopper.api.web.dto.GenerateBracketRequest;
import com.showstopper.api.web.dto.ReportMatchResultRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class MatchControllerWebTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private MatchService matchService;

    @Test
    void list_returns200() throws Exception {
        when(matchService.getMatchesForTournament(1)).thenReturn(List.of());

        mockMvc.perform(get("/tournaments/1/matches"))
                .andExpect(status().isOk());
    }

    @Test
    void generate_withBody_returns200() throws Exception {
        when(matchService.generateBracket(1, true)).thenReturn(List.of(Match.builder().id(1).build()));

        GenerateBracketRequest req = new GenerateBracketRequest();
        req.setSeedByRanking(true);

        mockMvc.perform(post("/tournaments/1/matches/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void report_returns200() throws Exception {
        when(matchService.reportResult(eq(99), any(ReportMatchResultRequest.class)))
                .thenReturn(Match.builder().id(99).build());

        ReportMatchResultRequest req = new ReportMatchResultRequest();
        req.setScoreA(1);
        req.setScoreB(0);

        mockMvc.perform(post("/tournaments/1/matches/99/report")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }
}

