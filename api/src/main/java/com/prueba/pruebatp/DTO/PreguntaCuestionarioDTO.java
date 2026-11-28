package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PreguntaCuestionarioDTO {
    private int idBloquePregunta;
    private int orden;
    private String texto;
    private String descripcion;
    private List<OpcionCuestionarioDTO> opciones = new ArrayList<>();
}
