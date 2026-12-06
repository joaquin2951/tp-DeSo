package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;


/**
 * Se usa para guardar la evaluación y para exportar las claves a Excel
 * */
public record AltaEvaluacionRequest(
        @Schema(example = "1")
        @NotNull(message = "Seleccione un puesto")
        @Positive(message = "El código de puesto debe ser positivo")
        Integer codigoPuesto,

        @NotEmpty(message = "No hay candidatos para evaluar")
        List<@Valid @NotNull ClaveCandidatoRequest> claves
)
{
    /** Las claves, convertidas al DTO que recibe {@code GestorDeEvaluaciones}. */
    public List<ClavesCandidatoDTO> clavesDTO() {
        return claves.stream().map(ClaveCandidatoRequest::aDTO).toList();
    }
}
