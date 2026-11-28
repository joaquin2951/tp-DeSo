package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Una fila del orden de mérito. estadoFinal vale "APROBADO" o "NO_APROBADO" para los cuestionarios completos
 * y el nombre del estado (ACTIVO, EN_PROCESO, INCOMPLETO, SIN_CONTESTAR) para el resto; la inicial de ese
 * nombre es el carácter que se muestra en la columna Estado.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LineaOrdenDeMeritoDTO {
    /** Posición dentro de su grupo (1, 2, 3...). 0 para el resto de los candidatos, que no se rankean. */
    private int posicionRanking;
    private String tipoDocumento;
    private String nroDocumento;
    private String nombreCandidato;
    private String apellidoCandidato;
    /** De 0 a 100. Null si el cuestionario no está completo. */
    private Double puntajeFinal;
    private String estadoFinal;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private LocalDate fechaUltimoIngreso;
    private int accesos;
}
