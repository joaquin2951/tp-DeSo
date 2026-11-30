package com.prueba.pruebatp.DTO.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos del login del candidato: documento y la clave del cuestionario. */
public record LoginCandidatoRequest(
        @Schema(example = "DNI")
        @NotBlank(message = "Seleccione el tipo de documento")
        @Pattern(regexp = "DNI|LE|LC|PP", message = "El tipo de documento debe ser DNI, LE, LC o PP")
        String tipoDocumento,

        @Schema(example = "29123456")
        @NotBlank(message = "Ingrese el número de documento")
        @Size(max = 15, message = "El número de documento es demasiado largo")
        String nroDocumento,

        @Schema(example = "DEMO0011")
        @NotBlank(message = "Ingrese la clave")
        @Size(max = 20, message = "La clave es demasiado larga")
        String clave) {
}
