package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrdenDeMeritoDTO {
    private int codigoPuesto;
    private String nombrePuesto;
    private String nombreEmpresa;
    private LocalDate fechaGeneracion;
    private int cantidadPostulantes;
    /** Evaluaciones incluidas en el orden ("Evaluación N - dd/MM/yyyy"). */
    private List<String> evaluaciones = new ArrayList<>();
    private List<LineaOrdenDeMeritoDTO> lineasRanking = new ArrayList<>();
}
