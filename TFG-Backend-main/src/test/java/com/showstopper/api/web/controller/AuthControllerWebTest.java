package com.showstopper.api.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.showstopper.api.core.security.AuthService;
import com.showstopper.api.core.security.discord.DiscordOAuthService;
import com.showstopper.api.web.dto.auth.LoginRequestDto;
import com.showstopper.api.web.dto.auth.RegisterRequestDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class AuthControllerWebTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private AuthService authService;
    @MockBean private DiscordOAuthService discordOAuthService;

    @Test
    void register_returns201() throws Exception {
        doNothing().when(authService).register(any(RegisterRequestDto.class));

        RegisterRequestDto req = new RegisterRequestDto();
        req.setUsername("user1");
        req.setEmail("u@example.com");
        req.setPassword("password");
        req.setRiotGameName("Game");
        req.setRiotTagLine("EUW");

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
    }

    @Test
    void register_invalidBody_returns400() throws Exception {
        RegisterRequestDto req = new RegisterRequestDto(); // missing required fields

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_returnsToken() throws Exception {
        when(authService.login(any(LoginRequestDto.class))).thenReturn("jwt-123");

        LoginRequestDto req = new LoginRequestDto();
        req.setEmail("u@example.com");
        req.setPassword("pw");

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-123"));
    }
}

