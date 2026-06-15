package com.showstopper.api.domain.model;

public enum TournamentStatus {
    DRAFT, // Borrador (solo visible por admin)
    OPEN, // Inscripciones abiertas
    ONGOING, // En curso
    FINISHED // Finalizado
}
