package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Un candidato con cuestionario COMPLETO para una función. idCuestionario identifica el cuestionario a comparar. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CandidatoEvaluadoDTO {
    private int idCuestionario;
    private String apellido;
    private String nombre;
    private String tipoDocumento;
    private String nroDocumento;
    private int nroCandidato;
    private LocalDate fechaFinalizacion;
}
