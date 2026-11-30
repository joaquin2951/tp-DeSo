package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Una competencia requerida por el puesto, con su puntaje mínimo. Va dentro de {@link PuestoRequest}. */
public record PuestoCompetenciaRequest(
        @Schema(example = "1")
        @NotNull(message = "Seleeccione una Competencia")
        @Positive(message = "El código de competencia debe ser positivo")
        Integer codigoCompetencia,

        @Schema(example = "6.5")
        @NotNull(message = "Ingrese el puntaje mínimo")
        @DecimalMin(value = "0.0", message = "El puntaje minimo debe estar entre 0 y 10")
        @DecimalMax(value = "10.0", message = "El puntaje mínimo debe estar entre 0 y 10")
        Double puntajeMinimo
) {
    /** Lo convierte al DTO que recibe {@code GestorDePuestos}. */
    public PuestoCompetenciaDTO aDTO() {
        return new PuestoCompetenciaDTO(codigoCompetencia, null, puntajeMinimo);
    }

}
