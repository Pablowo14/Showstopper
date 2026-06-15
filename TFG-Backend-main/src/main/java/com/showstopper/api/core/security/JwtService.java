package com.showstopper.api.core.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpiration;

    /**
     * Devuelve la clave secreta configurada para firmar/verificar JWT.
     *
     * @return clave secreta (Base64)
     */
    private String getSecretKey() {
        return secretKey;
    }

    // 1. GENERAR TOKEN
    /**
     * Genera un JWT simple para un usuario.
     *
     * @param userDetails detalles del usuario (username se usará como subject)
     * @return token JWT firmado
     */
    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }
    /**
     * Genera un JWT con claims extra proporcionados.
     *
     * @param extraClaims mapa de claims adicionales
     * @param userDetails detalles del usuario
     * @return token JWT firmado
     */
    public String generateToken(Map<String, Object> extraClaims, UserDetails userDetails) {
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername()) // El "DNI" dentro del token
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiration)) // Cuándo caduca
                .signWith(getSignInKey(), SignatureAlgorithm.HS256) // Firma digital
                .compact();
    }

    // 2. VALIDAR TOKEN
    /**
     * Comprueba si un token es válido para un usuario específico y que no esté expirado.
     *
     * @param token token JWT
     * @param userDetails detalles del usuario esperado
     * @return true si el token pertenece al usuario y no ha caducado
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername())) && !isTokenExpired(token);
    }

    // 3. LEER EL USUARIO DEL TOKEN
    /**
     * Extrae el nombre de usuario (subject) contenido en el token.
     *
     * @param token token JWT
     * @return nombre de usuario almacenado en el subject
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Parsea todas las claims del token validando su firma.
     *
     * @param token token JWT
     * @return claims del token
     */
    private Claims extractAllClaims(String token) {
        return Jwts
                .parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Indica si el token ha caducado.
     *
     * @param token token JWT
     * @return true si expiró
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Extrae la fecha de expiración del token.
     *
     * @param token token JWT
     * @return fecha de expiración
     */
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Construye la clave de firma HMAC a partir de la clave secreta (Base64).
     *
     * @return key para firma/verificación
     */
    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(getSecretKey());
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
