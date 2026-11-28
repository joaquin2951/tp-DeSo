package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultado único de guardarRespuestasBloque: o faltan preguntas por responder,
 * o se devuelve el bloque siguiente (null si el bloque guardado era el último).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoGuardadoBloqueDTO {
    private boolean preguntasSinResponder;
    private BloqueCuestionarioDTO siguienteBloque;
}
