package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuestoOrdenMeritoDTO {
    private int codigo;
    private String nombre;
    private String nombreEmpresa;
    /** "Apellido, Nombre" de los candidatos que tienen un cuestionario en alguna evaluación del puesto. */
    private List<String> candidatos = new ArrayList<>();
    /** Evaluaciones del puesto con al menos un cuestionario COMPLETO ("Evaluación N"). */
    private List<String> evaluacionesCompletas = new ArrayList<>();
}
