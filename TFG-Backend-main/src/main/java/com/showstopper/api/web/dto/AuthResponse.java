package com.showstopper.api.web.dto;

public class AuthResponse {
    private String token;

    /**
     * Crea una respuesta de autenticación con el JWT emitido.
     *
     * @param token token JWT
     */
    public AuthResponse(String token) {
        this.token = token;
    }

    /**
     * Devuelve el token JWT.
     *
     * @return token JWT
     */
    public String getToken() {
        return token;
    }

    /**
     * Establece el token JWT.
     *
     * @param token token JWT
     */
    public void setToken(String token) {
        this.token = token;
    }
}
