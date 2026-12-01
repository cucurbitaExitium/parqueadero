package com.parqueadero.dto;

import com.parqueadero.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CrearUsuarioRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Size(min = 3, max = 50, message = "El usuario debe tener entre 3 y 50 caracteres")
        String usuario,

        @NotBlank(message = "La clave es obligatoria")
        @Size(min = 6, max = 100, message = "La clave debe tener al menos 6 caracteres")
        String clave,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es valido")
        @Size(max = 150, message = "El correo no puede superar 150 caracteres")
        String correo,

        @NotNull(message = "El rol es obligatorio")
        Rol rol) {
}
