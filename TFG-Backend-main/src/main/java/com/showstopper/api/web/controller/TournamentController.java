package com.showstopper.api.web.controller;

import com.showstopper.api.core.exception.BusinessException;
import com.showstopper.api.web.dto.CreateTournamentRequest;
import com.showstopper.api.domain.model.Tournament;
import com.showstopper.api.domain.model.TournamentStatus;
import com.showstopper.api.domain.model.User;
import com.showstopper.api.domain.service.TournamentService;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;

/**
 * Controlador REST para la gestión de torneos.
 * Permite listar, consultar y administrar torneos en la plataforma.
 */
@RestController
@RequestMapping("/tournaments")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class TournamentController {

    private final TournamentService tournamentService;

    /**
     * Recupera la lista completa de torneos.
     * 
     * @return ResponseEntity con la lista de todos los torneos registrados.
     */
    @GetMapping
    public ResponseEntity<List<Tournament>> getAllTournaments() {
        return ResponseEntity.ok(tournamentService.getAllTournaments());
    }

    /**
     * Recupera la información detallada de un torneo específico.
     * 
     * @param id Identificador único del torneo.
     * @return ResponseEntity con el torneo encontrado.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Tournament> getTournamentById(@PathVariable Integer id) {
        return ResponseEntity.ok(tournamentService.getTournamentById(id));
    }

    /**
     * Crea un nuevo torneo en el sistema.
     * Solo accesible por usuarios con rol de administrador.
     * 
     * @param request Datos del torneo a crear (nombre, fecha, formato, etc.).
     * @param currentUser Usuario autenticado que realiza la petición.
     * @return ResponseEntity con el torneo recién creado.
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Tournament> createTournament(
            @Valid @RequestBody CreateTournamentRequest request,
            @AuthenticationPrincipal User currentUser) {
        return ResponseEntity.ok(tournamentService.createTournament(request, currentUser));
    }

    /**
     * Actualiza el estado de un torneo existente.
     * Solo accesible por usuarios con rol de administrador.
     * 
     * @param id Identificador único del torneo.
     * @param body Mapa que contiene el nuevo estado (status).
     * @return ResponseEntity con el torneo actualizado.
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Tournament> updateStatus(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body) {
        String statusRaw = body.get("status");
        if (statusRaw == null || statusRaw.isBlank()) {
            throw new BusinessException("El campo 'status' es obligatorio");
        }
        try {
            TournamentStatus newStatus = TournamentStatus.valueOf(statusRaw.toUpperCase());
            return ResponseEntity.ok(tournamentService.updateStatus(id, newStatus));
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Estado de torneo inválido: " + statusRaw);
        }
    }
}
