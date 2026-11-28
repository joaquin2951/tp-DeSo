package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuestoDTO {
    private int codigo;
    private String nombre;
    private String descripcion;
    private String nombreEmpresa;
    private List<PuestoCompetenciaDTO> competencias = new ArrayList<>();
}
