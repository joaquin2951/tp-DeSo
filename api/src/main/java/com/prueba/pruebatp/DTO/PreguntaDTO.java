package com.prueba.pruebatp.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class PreguntaDTO {
    private int idPregunta;
    private String nombre;
    private String pregunta;
    private String descripcion;
    private int codigoCompetencia;
    private String nombreCompetencia;
    private int codigoFactor;
    private String nombreFactor;
    private int idOpcionDeRespuesta;
    private String nombreOpcionDeRespuesta;
    private List<OpcionDTO> opciones = new ArrayList<>();
}
