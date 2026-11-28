package com.prueba.pruebatp.DTO;

import com.prueba.pruebatp.enums.EstadoCuestionario;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Datos del cuestionario que necesita la pantalla de instrucciones. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CuestionarioDTO {
    private int idCuestionario;
    private EstadoCuestionario estado;
    private int tiempoMaximoMinutos;
    /** INCOMPLETO: fecha en que se realizó el intento. SIN_CONTESTAR: fecha límite para iniciarlo. */
    private LocalDateTime fechaReferencia;
    private long segundosRestantes;
    private String textoInstrucciones;
}
