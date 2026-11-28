package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Opción elegida por el candidato para una pregunta del bloque. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaCandidatoDTO {
    private int idBloquePregunta;
    private int idOpcion;
}
