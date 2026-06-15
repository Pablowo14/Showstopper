package com.showstopper.api.domain.repository;

import com.showstopper.api.domain.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Integer> {
    /**
     * Busca un equipo activo por nombre exacto.
     *
     * @param name nombre del equipo
     * @return equipo activo si existe
     */
    @Query("""
        select t from Team t
        where (t.active is null or t.active = true)
          and t.name = :name
        """)
    Optional<Team> findActiveByName(@Param("name") String name);

    /**
     * Busca un equipo activo por tag exacto.
     *
     * @param tag tag del equipo
     * @return equipo activo si existe
     */
    @Query("""
        select t from Team t
        where (t.active is null or t.active = true)
          and t.tag = :tag
        """)
    Optional<Team> findActiveByTag(@Param("tag") String tag);

    /**
     * Busca equipos activos por nombre o tag (parcial) con paginación.
     *
     * @param q texto de búsqueda (puede ser null/vacío)
     * @param pageable paginación/orden
     * @return página de equipos
     */
    @Query("""
        select t
        from Team t
        where (t.active is null or t.active = true)
          and (:q is null or :q = ''
          or lower(t.name) like lower(concat('%', :q, '%'))
          or lower(t.tag)  like lower(concat('%', :q, '%')))
        """)
    Page<Team> search(@Param("q") String q, Pageable pageable);
}
