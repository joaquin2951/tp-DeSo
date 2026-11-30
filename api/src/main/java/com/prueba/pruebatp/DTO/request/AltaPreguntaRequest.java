package com.prueba.pruebatp.DTO.request;

import com.prueba.pruebatp.DTO.OpcionDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Alta de pregunta: sus textos, el factor al que pertenece, la opción de respuesta que usa y la
 * ponderación de cada ítem.
 */
public record AltaPreguntaRequest(
        @Schema(example = "TRABAJO BAJO PRESION")
        @NotBlank(message = "Ingrese el nombre de la pregunta")
        @Size(max = 255, message = "El nombre tiene como máximo 255 caracteres")
        String nombre,

        @Schema(example = "¿CON QUÉ FRECUENCIA CUMPLE LOS PLAZOS CUANDO TIENE VARIAS TAREAS A LA VEZ?")
        @NotBlank(message = "Ingrese el texto de la pregunta")
        @Size(max = 500, message = "La pregunta tiene como máximo 500 caracteres")
        String pregunta,

        @Size(max = 500, message = "La descripción tiene como máximo 500 caracteres")
        String descripcion,

        @Schema(example = "1")
        @NotNull(message = "Seleccione el factor")
        @Positive(message = "El código de factor debe ser positivo")
        Integer codigoFactor,

        @Schema(example = "1")
        @NotNull(message = "Seleccione la opción de respuesta")
        @Positive(message = "La opción de respuesta debe ser positiva")
        Integer idOpcionDeRespuesta,

        @NotEmpty(message = "Ingrese la ponderación de cada ítem")
        List<@Valid @NotNull PonderacionRequest> ponderaciones) {

    /** Las ponderaciones, convertidas al DTO que recibe {@code GestorDePreguntas}. */
    public List<OpcionDTO> ponderacionesDTO() {
        return ponderaciones.stream().map(PonderacionRequest::aDTO).toList();
    }
}
