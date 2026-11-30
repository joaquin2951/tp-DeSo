package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.enums.TipoCompetencia;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Alta de competencia. También sirve para la modificacióm: en ese caso el código sale de
 * la ruta y el de este objeto se ignora.
 */
public record CompetenciaRequest(
        @Schema(example = "11")
        @NotNull(message = "Ingrese el código")
        @Positive(message = "El código debe ser un número positivo")
        Integer codigo,

        @Schema(example = "NEGOCIACION")
        @NotBlank(message = "Ingrese el nombre de la competencia")
        @Size(max = 255, message = "El nombre tiene como máximo 255 caracteres")
        String nombre,

        @Schema(example = "CAPACIDAD PARA LLEGAR A ACUERDOS")
        @Size(max = 255, message = "La descripción tiene como máximo 255 caracteres")
        String descripcion,

        @Schema(example = "ACTITUDINAL")
        @NotNull(message = "Seleccione el tipo de competencia")
        TipoCompetencia tipo
) {
}
