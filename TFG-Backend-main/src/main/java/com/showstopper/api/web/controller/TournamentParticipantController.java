package com.showstopper.api.web.controller;

import com.showstopper.api.web.dto.ParticipantResponse;
import com.showstopper.api.web.dto.RegisterParticipantRequest;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.service.TournamentParticipantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.CrossOrigin;

import java.util.List;

@RestController
@RequestMapping("/tournaments/{tournamentId}/participants")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
/**
 * Controlador REST para la gestión de participantes de un torneo.
 */
public class TournamentParticipantController {

    private final TournamentParticipantService participantService;

    /**
     * Registra un equipo como participante en un torneo.
     *
     * @param tournamentId id del torneo
     * @param req datos de registro del equipo
     * @param currentUser usuario autenticado (debe ser el capitán)
     * @return datos de la participación creada
     */
    @PostMapping
    public ResponseEntity<ParticipantResponse> register(
            @PathVariable Integer tournamentId,
            @Valid @RequestBody RegisterParticipantRequest req,
            @AuthenticationPrincipal User currentUser) {

        ParticipantResponse resp = participantService.registerTeam(tournamentId, req, currentUser);
        return ResponseEntity.ok(resp);
    }

    /**
     * Lista los participantes de un torneo.
     *
     * @param tournamentId id del torneo
     * @return lista de participantes
     */
    @GetMapping
    public ResponseEntity<List<ParticipantResponse>> list(@PathVariable Integer tournamentId) {
        return ResponseEntity.ok(participantService.listParticipants(tournamentId));
    }

    /**
     * Desinscribe un equipo del torneo.
     *
     * @param tournamentId id del torneo
     * @param teamId id del equipo a desinscribir
     * @param currentUser usuario autenticado que solicita la desinscripción
     * @return 204 No Content
     */
    @DeleteMapping
    public ResponseEntity<Void> unregister(@PathVariable Integer tournamentId,
                                           @RequestParam Integer teamId,
                                           @AuthenticationPrincipal User currentUser) {
        participantService.unregisterTeam(tournamentId, teamId, currentUser);
        return ResponseEntity.noContent().build();
    }

    /**
     * Elimina una participación por id (solo ADMIN).
     *
     * @param tournamentId id del torneo
     * @param participantId id de la participación
     * @return 204 No Content
     */
    @DeleteMapping("/{participantId}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> removeParticipant(@PathVariable Integer tournamentId,
                                                  @PathVariable Integer participantId) {
        participantService.adminRemoveParticipant(participantId);
        return ResponseEntity.noContent().build();
    }
}
