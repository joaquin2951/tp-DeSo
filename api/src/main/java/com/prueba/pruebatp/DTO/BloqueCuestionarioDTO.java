package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BloqueCuestionarioDTO {
    private int idCuestionario;
    private int numeroBloque;
    private int totalBloques;
    private boolean esUltimoBloque;
    private long segundosRestantes;
    private List<PreguntaCuestionarioDTO> preguntas = new ArrayList<>();
}
