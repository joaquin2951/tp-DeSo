package com.prueba.pruebatp.DTO.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Datos del login del consultor. */
public record LoginConsultorRequest(
        @Schema(example = "ADMIN")
        @NotBlank(message = "Ingrese el usuario")
        @Size(max = 15, message = "El usuario tiene como máximo 15 caracteres")
        String usuario,

        @Schema(example = "123")
        @NotBlank(message = "Ingrese la contraseña")
        @Size(max = 20, message = "La contraseña tiene como máximo 20 caracteres")
        String contrasenia) {
}
