package com.showstopper.api.web.controller;

import com.showstopper.api.web.dto.GenerateBracketRequest;
import com.showstopper.api.domain.model.Match;
import com.showstopper.api.domain.service.MatchService;
import com.showstopper.api.web.dto.ReportMatchResultRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para la gestión de partidos (matches) dentro de un torneo.
 */
@RestController
@RequestMapping("/tournaments/{tournamentId}/matches")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class MatchController {

    private final MatchService matchService;

    /**
     * Genera el cuadro (bracket) del torneo.
     * 
     * @param tournamentId Identificador del torneo.
     * @param req Opciones de generación (ej: si se usa ranking para el sembrado).
     * @return ResponseEntity con la lista de partidos de la primera ronda creados.
     */
    @PostMapping("/generate")
    public ResponseEntity<List<Match>> generate(@PathVariable Integer tournamentId,
                                                @RequestBody(required = false) GenerateBracketRequest req) {
        boolean seed = req != null && req.isSeedByRanking();
        List<Match> created = matchService.generateBracket(tournamentId, seed);
        return ResponseEntity.ok(created);
    }

    /**
     * Lista todos los partidos de un torneo.
     * 
     * @param tournamentId Identificador del torneo.
     * @return ResponseEntity con la lista de partidos.
     */
    @GetMapping
    public ResponseEntity<List<Match>> list(@PathVariable Integer tournamentId) {
        return ResponseEntity.ok(matchService.getMatchesForTournament(tournamentId));
    }

    /**
     * Reporta manualmente el resultado de un partido.
     * 
     * @param tournamentId Identificador del torneo.
     * @param matchId Identificador del partido.
     * @param req Datos del resultado (puntuaciones).
     * @return ResponseEntity con el partido actualizado.
     */
    @PostMapping("/{matchId}/report")
    public ResponseEntity<Match> report(@PathVariable Integer tournamentId,
                                        @PathVariable Integer matchId,
                                        @RequestBody ReportMatchResultRequest req) {
        Match updated = matchService.reportResult(matchId, req);
        return ResponseEntity.ok(updated);
    }

    /**
     * Verifica y reporta automáticamente el resultado de un partido usando la API de Riot Games.
     * 
     * @param tournamentId Identificador del torneo.
     * @param matchId Identificador del partido.
     * @return ResponseEntity con el partido actualizado tras la verificación.
     */
    @PostMapping("/{matchId}/verify-riot")
    public ResponseEntity<Match> verifyWithRiot(@PathVariable Integer tournamentId,
                                                @PathVariable Integer matchId) {
        Match updated = matchService.verifyWithRiot(matchId);
        return ResponseEntity.ok(updated);
    }
}
