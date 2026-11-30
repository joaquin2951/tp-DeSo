package com.prueba.pruebatp.DTO.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * Puesto y evaluaciones elegidas para el orden de mérito. Se usa para generarlo
 * ({@code POST /api/orden-de-merito}) y para la versión imprimible.
 * <p>
 * Llegan solo los ids: el gestor busca las evaluaciones y verifica que sean del puesto.
 */
public record OrdenDeMeritoRequest(
        @Schema(example = "1")
        @NotNull(message = "Seleccione el puesto")
        @Positive(message = "El código de puesto debe ser positivo")
        Integer codigoPuesto,
        @Schema(example = "[1,2]")
        @NotEmpty(message = "Seleccione al menos una evaluación")
        List<@NotNull @Positive Integer> idsEvaluacion
) {
}
