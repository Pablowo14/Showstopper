package com.showstopper.api.domain.repository;

import com.showstopper.api.domain.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    // Spring Data JPA crea las consultas SQL automáticamente por el nombre del método:
    
    /**
     * Busca un usuario por email (usado como username de Spring Security/JWT).
     *
     * @param email email de login
     * @return usuario si existe
     */
    Optional<User> findByEmail(String email);
    
    /**
     * Busca un usuario por username público.
     *
     * @param username username público
     * @return usuario si existe
     */
    Optional<User> findByUsername(String username);

    /**
     * Busca un usuario por discordId vinculado.
     *
     * @param discordId id de Discord
     * @return usuario si existe
     */
    Optional<User> findByDiscordId(String discordId);

    /**
     * Busca un usuario por PUUID de Riot vinculado.
     *
     * @param riotPuuid puuid Riot
     * @return usuario si existe
     */
    Optional<User> findByRiotPuuid(String riotPuuid);

    /**
     * Comprueba si existe un usuario con PUUID Riot.
     *
     * @param riotPuuid puuid Riot
     * @return true si existe
     */
    boolean existsByRiotPuuid(String riotPuuid);
    
    /**
     * Comprueba si existe un usuario con email.
     *
     * @param email email
     * @return true si existe
     */
    boolean existsByEmail(String email);
    
    /**
     * Comprueba si existe un usuario con username público.
     *
     * @param username username público
     * @return true si existe
     */
    boolean existsByUsername(String username);

    /**
     * Lista usuarios que tienen Riot vinculado.
     *
     * @return lista de usuarios con {@code riotPuuid != null}
     */
    java.util.List<User> findAllByRiotPuuidIsNotNull();

    /**
     * Usuarios de demo insertados por seed (emails {@code seed.*@...}).
     */
    java.util.List<User> findByEmailStartingWith(String prefix);
}
