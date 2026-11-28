package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Opción de una pregunta: un ítem de la opción de respuesta con su ponderación (null = inválida / sin cargar). */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpcionDTO {
    private int idItemOpcion;
    private int ordenVisualizacion;
    private String descripcion;
    private Double ponderacion;
}
