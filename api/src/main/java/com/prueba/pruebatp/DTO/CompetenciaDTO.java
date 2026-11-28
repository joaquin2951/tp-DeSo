package com.prueba.pruebatp.DTO;

import com.prueba.pruebatp.enums.TipoCompetencia;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompetenciaDTO {
    private int codigo;
    private String nombre;
    private String descripcion;
    private TipoCompetencia tipo;

    public CompetenciaDTO(int codigo, String nombre, String descripcion) {
        this(codigo, nombre, descripcion, null);
    }
}
