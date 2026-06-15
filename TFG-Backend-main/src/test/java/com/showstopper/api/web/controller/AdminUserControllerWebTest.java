package com.showstopper.api.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.showstopper.api.core.exception.GlobalExceptionHandler;
import com.showstopper.api.domain.model.Role;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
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
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminUserControllerWebTest {

    @Mock private UserRepository userRepository;

    @InjectMocks private AdminUserController controller;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void list_returnsUsersSortedByCreatedAt() throws Exception {
        User older = User.builder().id(1).username("a").email("a@x.com").createdAt(LocalDateTime.parse("2024-01-01T00:00:00")).build();
        User newer = User.builder().id(2).username("b").email("b@x.com").createdAt(LocalDateTime.parse("2025-01-01T00:00:00")).build();
        when(userRepository.findAll()).thenReturn(List.of(older, newer));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    void setEnabled_updatesUser() throws Exception {
        User user = User.builder().id(5).username("u").email("u@x.com").enabled(true).role(Role.USER).build();
        when(userRepository.findById(5)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(patch("/admin/users/5/enabled")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("enabled", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void setEnabled_notFound_returns404() throws Exception {
        when(userRepository.findById(99)).thenReturn(Optional.empty());

        mockMvc.perform(patch("/admin/users/99/enabled")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("enabled", true))))
                .andExpect(status().isNotFound());
    }
}
