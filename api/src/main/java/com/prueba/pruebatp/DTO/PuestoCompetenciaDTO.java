package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuestoCompetenciaDTO {
    private int codigoCompetencia;
    private String nombreCompetencia;
    private Double puntajeMinimo;
}
