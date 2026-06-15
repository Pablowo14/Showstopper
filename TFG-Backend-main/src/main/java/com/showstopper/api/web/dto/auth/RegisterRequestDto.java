package com.showstopper.api.web.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequestDto {

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 3, max = 20, message = "El usuario debe tener entre 3 y 20 caracteres")
    private String username;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres")
    private String password;

    @NotBlank(message = "El email es obligatorio")
    @Email(message = "El formato del email no es válido")
    private String email;

    // Datos para buscar en Riot API
    @NotBlank(message = "El Riot ID (Game Name) es obligatorio")
    private String riotGameName; // Ejemplo: "Faker"

    @NotBlank(message = "El Riot Tag (Tag Line) es obligatorio")
    private String riotTagLine; // Ejemplo: "T1"
}
