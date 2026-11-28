package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluacionDTO {
    private int idEvaluacion;
    private int nroEvaluacion;
    private String nombrePuesto;
    private LocalDate fechaCreacion;
    private int cantidadCuestionarios;
}
