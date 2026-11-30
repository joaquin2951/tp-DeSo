package com.prueba.pruebatp.DTO.request;


import com.prueba.pruebatp.DTO.RespuestaCandidatoDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** La opción que el candidato eligió para una pregunta del bloque. Va dentro de {@link RespuestasBloqueRequest}. */
public record RespuestaRequest(
        @Schema(description = "Id de la pregunta dentro del bloque, como viene en BloqueCuestionarioDTO", example = "1")
        @NotNull(message = "Falta la pregunta")
        @Positive(message = "El id de la pregunta debe ser positivo")
        Integer idBloquePregunta,
        @Schema(description = "Id de la opción elegida, como viene en BloqueCuestionarioDTO", example = "1")
        @NotNull(message = "Falta la opción elegida")
        @Positive(message = "El id de la opción debe ser positivo")
        Integer idOpcion
) {
    /**Lo conivrte al DTO que reecibve {@code GestorDeCuestionario}. */
    public RespuestaCandidatoDTO aDTO(){
        return new RespuestaCandidatoDTO(idBloquePregunta, idOpcion);
    }
}
