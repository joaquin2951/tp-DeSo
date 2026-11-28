package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Opción que ve el candidato */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpcionCuestionarioDTO {
    private int idOpcion;
    private String descripcion;
}
