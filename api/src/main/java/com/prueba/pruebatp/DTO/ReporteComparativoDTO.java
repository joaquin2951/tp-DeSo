package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReporteComparativoDTO {
    private LocalDate emitidoFecha;
    private LocalTime emitidoHora;
    private String nombreFuncion;
    private String nombreEmpresa;
    private String nombreUsuarioEmision;
    private String dniUsuarioEmision;
    private String nombreCandidato;
    private String dniCandidato;
    /** APROBADO si el candidato alcanza el puntaje requerido en todas las competencias de la función. */
    private boolean aprobado;
    /** Una fila por competencia (sin la fila TOTAL). */
    private List<FilaComparativaDTO> filasCompetencias = new ArrayList<>();

    /** Fila TOTAL de la tabla: suma de lo requerido y de lo obtenido. */
    public FilaComparativaDTO getFilaTotal() {
        double requerido = filasCompetencias.stream().mapToDouble(FilaComparativaDTO::getPuntajeRequerido).sum();
        double obtenido = filasCompetencias.stream().mapToDouble(FilaComparativaDTO::getPuntajeObtenido).sum();
        return new FilaComparativaDTO("TOTAL:", requerido, obtenido, true);
    }
}
