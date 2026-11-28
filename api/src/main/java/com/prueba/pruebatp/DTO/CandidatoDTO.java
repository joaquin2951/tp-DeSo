package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Datos del candidato. Lo devuelve la autenticación. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CandidatoDTO {
    private int legajo;
    private String nombre;
    private String apellido;
}
