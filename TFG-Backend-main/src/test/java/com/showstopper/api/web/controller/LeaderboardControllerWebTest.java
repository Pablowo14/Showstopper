package com.showstopper.api.web.controller;

import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaderboardControllerWebTest {

    @Mock private UserRepository userRepository;

    @InjectMocks private LeaderboardController controller;

    @Test
    void getLeaderboard_ordersByTierAndWinRate() {
        User low = User.builder()
                .id(1)
                .username("bronze")
                .riotSummonerName("Bronze#EU")
                .rankTier("BRONZE")
                .rankDivision("IV")
                .soloWins(10)
                .soloLosses(10)
                .build();
        User high = User.builder()
                .id(2)
                .username("diamond")
                .riotSummonerName("Diamond#EU")
                .rankTier("DIAMOND")
                .rankDivision("I")
                .soloWins(20)
                .soloLosses(0)
                .build();

        when(userRepository.findAllByRiotPuuidIsNotNull()).thenReturn(new ArrayList<>(List.of(low, high)));

        ResponseEntity<List<Map<String, Object>>> response = controller.getLeaderboard();

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        List<Map<String, Object>> body = response.getBody();
        assertThat(body).hasSize(2);
        assertThat(body.get(0).get("rankTier")).isEqualTo("DIAMOND");
        assertThat(body.get(0).get("winRate")).isEqualTo("100%");
        assertThat(body.get(1).get("rankTier")).isEqualTo("BRONZE");
        assertThat(body.get(1).get("winRate")).isEqualTo("50%");
    }

    @Test
    void getLeaderboard_emptyList() {
        when(userRepository.findAllByRiotPuuidIsNotNull()).thenReturn(new ArrayList<>());

        ResponseEntity<List<Map<String, Object>>> response = controller.getLeaderboard();

        assertThat(response.getBody()).isEmpty();
    }
}
