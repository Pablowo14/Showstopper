package com.showstopper.api.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentFormat;
import com.showstopper.api.domain.service.TournamentService;
import com.showstopper.api.web.dto.CreateTournamentRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TournamentControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TournamentService tournamentService;

    @Test
    void createTournament_requiresAdminRole() throws Exception {
        CreateTournamentRequest req = new CreateTournamentRequest();
        req.setName("Cup");
        req.setFormat(TournamentFormat.SINGLE_ELIMINATION);
        req.setMaxTeams(8);
        req.setStartDate(java.time.LocalDateTime.now().plusDays(1));

        when(tournamentService.createTournament(any(), any()))
                .thenReturn(Tournament.builder().id(1).name("Cup").build());

        mockMvc.perform(post("/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createTournament_allowsAdmin() throws Exception {
        CreateTournamentRequest req = new CreateTournamentRequest();
        req.setName("Cup");
        req.setFormat(TournamentFormat.SINGLE_ELIMINATION);
        req.setMaxTeams(8);
        req.setStartDate(java.time.LocalDateTime.now().plusDays(1));

        when(tournamentService.createTournament(any(), any())).thenReturn(Tournament.builder().id(1).name("Cup").build());

        mockMvc.perform(post("/tournaments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }
}

