package com.showstopper.api.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.showstopper.api.domain.model.LanePosition;
import com.showstopper.api.domain.model.Team;
import com.showstopper.api.domain.model.TeamMember;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.TeamMemberRepository;
import com.showstopper.api.domain.service.TeamService;
import com.showstopper.api.web.dto.CreateTeamRequest;
import com.showstopper.api.web.dto.JoinTeamRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class TeamControllerWebTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private TeamService teamService;
    @MockBean private TeamMemberRepository teamMemberRepository;

    @Test
    void createTeam_returns200() throws Exception {
        User user = User.builder().id(1).username("u").email("u@x.com").build();
        Team team = Team.builder().id(10).name("Team").tag("TAG").captain(user).build();

        when(teamService.createTeam(any(CreateTeamRequest.class), any(User.class))).thenReturn(team);
        when(teamMemberRepository.findByTeamId(10)).thenReturn(List.of());

        CreateTeamRequest req = new CreateTeamRequest();
        req.setName("Team");
        req.setTag("TAG");
        req.setPosition(LanePosition.TOP);

        mockMvc.perform(post("/teams")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void joinTeam_returns200() throws Exception {
        User user = User.builder().id(2).username("u2").email("u2@x.com").build();
        Team team = Team.builder().id(10).name("Team").tag("TAG").captain(user).build();

        when(teamService.joinTeam(any(JoinTeamRequest.class), any(User.class))).thenReturn(team);
        when(teamMemberRepository.findByTeamId(10)).thenReturn(List.of());

        JoinTeamRequest req = new JoinTeamRequest();
        req.setTeamId(10);
        req.setPosition(LanePosition.MID);

        mockMvc.perform(post("/teams/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    @Test
    void getMyTeam_returns200() throws Exception {
        User user = User.builder().id(3).username("u3").email("u3@x.com").build();
        Team team = Team.builder().id(11).name("Team2").tag("T2").captain(user).build();

        when(teamMemberRepository.findByUser(any(User.class)))
                .thenReturn(Optional.of(TeamMember.builder().team(team).user(user).build()));
        when(teamMemberRepository.findByTeamId(11)).thenReturn(List.of());

        // Note: /teams/me is secured in real runtime; filters are disabled in this web test.
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/teams/me"))
                .andExpect(status().isOk());
    }

    @Test
    void leaveTeam_returns200() throws Exception {
        doNothing().when(teamService).leaveTeam(any(User.class));

        mockMvc.perform(delete("/teams/me/leave"))
                .andExpect(status().isOk());
    }
}

