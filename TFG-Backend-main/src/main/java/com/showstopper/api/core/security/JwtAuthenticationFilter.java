package com.showstopper.api.core.security;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    /**
     * Filtro JWT que autentica peticiones con cabecera {@code Authorization: Bearer <token>}.
     * Si el token es válido, establece la autenticación en el {@link SecurityContextHolder}.
     *
     * @param request request HTTP
     * @param response response HTTP
     * @param filterChain cadena de filtros
     * @throws ServletException si falla el filtrado
     * @throws IOException si falla I/O
     */
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        // Si es una ruta de autenticación, no aplicar el filtro de validación estricta aquí
        String path = request.getServletPath();
        if (path.contains("/auth")) {
            filterChain.doFilter(request, response);
            return;
        }

        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String username;

        // 1. ¿Tiene cabecera Authorization y empieza por "Bearer "?
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. Extraer el token (quitar "Bearer ")
        jwt = authHeader.substring(7);

        // 3. Extraer el usuario del token
        try {
            username = jwtService.extractUsername(jwt);
            System.out.println(">>> JWT Extraído para usuario: " + username);
        } catch (Exception e) {
            System.out.println(">>> Error extrayendo JWT: " + e.getMessage());
            filterChain.doFilter(request, response);
            return;
        }

        // 4. Si hay usuario y NO está autenticado todavía en el contexto
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Buscamos al usuario en la base de datos
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);

            // 5. Validar el token
            if (jwtService.isTokenValid(jwt, userDetails)) {
                System.out.println(">>> JWT Válido para: " + username);
                // 6. Crear la "ficha" de autenticación para Spring
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities());

                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request));

                // 7. ¡Usuario autenticado!
                SecurityContextHolder.getContext().setAuthentication(authToken);
            } else {
                System.out.println(">>> JWT Inválido para: " + username);
            }
        }

        // Continuar con el siguiente filtro
        filterChain.doFilter(request, response);
    }
}
