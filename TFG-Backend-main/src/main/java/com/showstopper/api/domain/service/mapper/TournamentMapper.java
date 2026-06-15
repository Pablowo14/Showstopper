package com.showstopper.api.domain.service.mapper;

import com.showstopper.api.web.dto.CreateTournamentRequest;
import com.showstopper.api.domain.model.Tournament;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TournamentMapper {

    /**
     * Convierte una petición de creación de torneo en entidad {@link Tournament}.
     * Campos gestionados por lógica de negocio (id, status, createdAt) se ignoran.
     *
     * @param request DTO de creación
     * @return entidad Tournament para persistir
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Tournament toEntity(CreateTournamentRequest request);
}
