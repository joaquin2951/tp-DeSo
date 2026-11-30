package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Alta de puesto. También sirve para la modificación.
 */

public record PuestoRequest(
        @Schema(example = "20")
        @NotNull(message = "Ingrese el código")
        @Positive(message = "El código debe ser un número positivo")
        Integer codigo,

        @Schema(example = "DESARROLLADOR FRONTEND")
        @NotBlank(message = "Ingrese el nombre del puesto")
        @Size(max = 255, message = "El nombre tiene como máximo 255 caracteres")
        String nombre,

        @Schema(example = "DESARROLLO DE INTERFACES WEB")
        @Size(max = 255, message = "La descripción tiene como máximo 255 caracteres")
        String descripcion,

        @Schema(example = "TECNOSOFT")
        @NotBlank(message = "Ingrese la empresa")
        @Size(max = 255, message = "La empresa tiene como máximo 255 caracteres")
        String empresa,

        @NotEmpty(message = "El puesto debe tener al menos una competencia")
        List<@Valid @NotNull PuestoCompetenciaRequest> competencias) {

    /** Las competencias, convertidas al DTO que recibe {@code GestorDePuestos}. */
    public List<PuestoCompetenciaDTO> competenciasDTO() {
        return competencias.stream().map(PuestoCompetenciaRequest::aDTO).toList();
    }
}
