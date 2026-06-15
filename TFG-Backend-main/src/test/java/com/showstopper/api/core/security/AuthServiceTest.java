package com.showstopper.api.core.security;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.core.exception.ResourceNotFoundException;
import com.showstopper.api.domain.model.Role;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import com.showstopper.api.domain.service.RiotApiService;
import com.showstopper.api.web.dto.auth.LoginRequestDto;
import com.showstopper.api.web.dto.auth.RegisterRequestDto;
import com.showstopper.api.web.dto.riot.RiotAccountDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RiotApiService riotApiService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_throwsWhenUsernameAlreadyExists() {
        RegisterRequestDto req = new RegisterRequestDto();
        req.setUsername("pepe");
        req.setEmail("pepe@example.com");

        when(userRepository.existsByUsername("pepe")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya está en uso");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_savesUserWithRiotDataAndEncodedPassword() {
        RegisterRequestDto req = new RegisterRequestDto();
        req.setUsername("pepe");
        req.setEmail("pepe@example.com");
        req.setPassword("plain");
        req.setRiotGameName("Game");
        req.setRiotTagLine("EUW");

        when(userRepository.existsByUsername("pepe")).thenReturn(false);
        when(userRepository.existsByEmail("pepe@example.com")).thenReturn(false);

        RiotAccountDto riot = new RiotAccountDto();
        riot.setPuuid("puuid-1");
        riot.setGameName("Game");
        riot.setTagLine("EUW");
        when(riotApiService.getAccount("Game", "EUW")).thenReturn(riot);

        when(passwordEncoder.encode("plain")).thenReturn("ENC");

        authService.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        // In this project User#getUsername() is overridden for Spring Security and returns the email.
        assertThat(saved.getPublicUsername()).isEqualTo("pepe");
        assertThat(saved.getEmail()).isEqualTo("pepe@example.com");
        assertThat(saved.getPassword()).isEqualTo("ENC");
        assertThat(saved.getRiotPuuid()).isEqualTo("puuid-1");
        assertThat(saved.getRiotSummonerName()).isEqualTo("Game#EUW");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getEnabled()).isTrue();
    }

    @Test
    void login_authenticatesAndReturnsJwt() {
        LoginRequestDto req = new LoginRequestDto();
        req.setEmail("a@b.com");
        req.setPassword("pw");

        User user = User.builder().id(7).email("a@b.com").username("u").build();
        when(userRepository.findByEmail("a@b.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(user)).thenReturn("jwt-123");

        String token = authService.login(req);

        assertThat(token).isEqualTo("jwt-123");
        verify(authenticationManager).authenticate(any());
        verify(jwtService).generateToken(user);
    }

    @Test
    void login_throwsWhenUserNotFound() {
        LoginRequestDto req = new LoginRequestDto();
        req.setEmail("missing@b.com");
        req.setPassword("pw");

        when(userRepository.findByEmail("missing@b.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Usuario no encontrado");
    }
}

