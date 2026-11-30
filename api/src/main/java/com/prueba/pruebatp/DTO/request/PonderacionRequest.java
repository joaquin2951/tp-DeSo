package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.OpcionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * La ponderación que la pregunta le da a un ítem de su opción de respuesta. Va dentro de
 * {@link AltaPreguntaRequest} y {@link ModificarPreguntaRequest}. Que sumen 10 lo controla el gestor.
 */
public record PonderacionRequest(
        @Schema(example = "1")
        @NotNull(message = "Falta el ítem de la ponderación")
        @Positive(message = "El id del ítem debe ser positivo")
        Integer idItemOpcion,
        @Schema(example = "5")
        @NotNull(message = "Ingrese la ponderación de cada ítem")
        @PositiveOrZero(message = "La ponderación no puede ser negativa")
        Double ponderacion
) {
    public OpcionDTO aDTO(){
        return new OpcionDTO(idItemOpcion, 0 , null, ponderacion);
    }
}
