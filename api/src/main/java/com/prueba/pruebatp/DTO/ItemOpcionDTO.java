package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemOpcionDTO {
    private int idItemOpcion;
    private int ordenVisualizacion;
    private String descripcion;
}
