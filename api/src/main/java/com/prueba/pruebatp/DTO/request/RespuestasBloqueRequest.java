package com.prueba.pruebatp.DTO.request;


import com.prueba.pruebatp.DTO.RespuestaCandidatoDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Respuestas de un bloque del cuestionario. El número de bloque sale de la ruta.
 * <p>
 * La lista puede venir incompleta o vacía
 */
public record RespuestasBloqueRequest(
        @NotNull(message = "Faltan las respuestas")
        List<@Valid @NotNull RespuestaRequest> respuestas) {

    /** Las respuestas, convertidas al DTO que recibe {@code GestorDeCuestionario}. */
    public List<RespuestaCandidatoDTO> respuestasDTO() {
        return respuestas.stream().map(RespuestaRequest::aDTO).toList();
    }
}
