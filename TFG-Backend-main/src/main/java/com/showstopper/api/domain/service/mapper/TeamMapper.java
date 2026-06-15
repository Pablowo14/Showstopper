package com.showstopper.api.domain.service.mapper;

import com.showstopper.api.web.dto.CreateTeamRequest;
import com.showstopper.api.domain.model.Team;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TeamMapper {

    /**
     * Convierte una petición de creación de equipo en entidad {@link Team}.
     * Campos gestionados por lógica de negocio (id, captain, members) se ignoran.
     *
     * @param request DTO de creación
     * @return entidad Team para persistir
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "captain", ignore = true)
    @Mapping(target = "members", ignore = true)
    @Mapping(target = "active", ignore = true)
    Team toEntity(CreateTeamRequest request);
}
