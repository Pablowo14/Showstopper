package com.showstopper.api.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.showstopper.api.domain.service.TournamentParticipantService;
import com.showstopper.api.web.dto.ParticipantResponse;
import com.showstopper.api.web.dto.RegisterParticipantRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TournamentParticipantControllerWebTest {

    @Mock private TournamentParticipantService participantService;

    @InjectMocks private TournamentParticipantController controller;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .build();
    }

    @Test
    void register_returnsOk() throws Exception {
        ParticipantResponse resp = ParticipantResponse.builder()
                .id(1)
                .teamId(10)
                .teamName("T1")
                .registeredAt(LocalDateTime.now())
                .build();
        when(participantService.registerTeam(eq(3), any(RegisterParticipantRequest.class), any()))
                .thenReturn(resp);

        RegisterParticipantRequest req = new RegisterParticipantRequest();
        req.setTeamId(10);

        mockMvc.perform(post("/tournaments/3/participants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teamName").value("T1"));
    }

    @Test
    void list_returnsParticipants() throws Exception {
        when(participantService.listParticipants(3)).thenReturn(List.of(
                ParticipantResponse.builder().id(1).teamId(10).teamName("T1").build()
        ));

        mockMvc.perform(get("/tournaments/3/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].teamId").value(10));
    }

    @Test
    void unregister_returnsNoContent() throws Exception {
        doNothing().when(participantService).unregisterTeam(eq(3), eq(10), any());

        mockMvc.perform(delete("/tournaments/3/participants").param("teamId", "10"))
                .andExpect(status().isNoContent());
    }

    @Test
    void removeParticipant_returnsNoContent() throws Exception {
        doNothing().when(participantService).adminRemoveParticipant(7);

        mockMvc.perform(delete("/tournaments/3/participants/7"))
                .andExpect(status().isNoContent());
    }
}
