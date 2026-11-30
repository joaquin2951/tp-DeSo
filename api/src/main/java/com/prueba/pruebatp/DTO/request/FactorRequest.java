package com.prueba.pruebatp.DTO.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Alta de factor. Para la modificación se usan los mismos datos, salvo
 * {@code codigoCompetencia} porque un factor NO cambia de competencia.
 */
public record FactorRequest(
        @Schema(example = "50")
        @NotNull(message = "Ingrese el código")
        @Positive(message = "El código debe ser un número positivo")
        Integer codigo,

        @Schema(example = "ESCUCHA ACTIVA")
        @NotBlank(message = "Ingrese el nombre del factor")
        @Size(max = 255, message = "El nombre tiene como máximo 255 caracteres")
        String nombre,

        @Schema(example = "ATIENDE Y COMPRENDE LO QUE PLANTEA EL OTRO")
        @Size(max = 255, message = "La descripción tiene como máximo 255 caracteres")
        String descripcion,

        @Schema(example = "11")
        @NotNull(message = "Seleccione la competencia")
        @Positive(message = "El código de competencia debe ser positivo")
        Integer codigoCompetencia,

        @Schema(example = "1")
        @NotNull(message = "Seleccione el número de orden")
        @Positive(message = "El número de orden debe ser positivo")
        Integer nroOrden)
{
}
