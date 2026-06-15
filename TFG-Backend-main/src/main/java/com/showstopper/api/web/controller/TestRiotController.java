package com.showstopper.api.web.controller;

import com.showstopper.api.domain.service.RiotApiService;
import com.showstopper.api.domain.service.UserService;
import com.showstopper.api.web.dto.riot.RiotAccountDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/test-riot")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class TestRiotController {

    private final RiotApiService riotService;
    private final UserService userService;

    @GetMapping("/{name}/{tag}")
    /**
     * Endpoint de prueba que busca una cuenta en Riot por nombre y tag.
     *
     * @param name nombre del invocador
     * @param tag tag del invocador
     * @return datos de la cuenta obtenidos desde Riot
     */
    public RiotAccountDto buscarCuenta(@PathVariable String name, @PathVariable String tag) {
        return riotService.getAccount(name, tag);
    }

    /**
     * Actualiza icono y ranked en BD para usuarios seed ({@code seed.*@...}).
     * Uso local: POST http://localhost:8080/api/test-riot/refresh-seed-leaderboard
     */
    @PostMapping("/refresh-seed-leaderboard")
    public ResponseEntity<Map<String, Object>> refreshSeedLeaderboard() {
        return ResponseEntity.ok(userService.refreshSeedPlayersFromRiot());
    }
}
