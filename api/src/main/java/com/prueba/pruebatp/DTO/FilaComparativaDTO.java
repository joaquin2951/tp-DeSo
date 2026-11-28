package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Una fila del reporte comparativo: lo requerido por la función vs lo obtenido por el candidato en una competencia.
 * La fila TOTAL (total = true) suma los valores de todas las competencias.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FilaComparativaDTO {
    private String nombreCompetencia;
    private double puntajeRequerido;
    private double puntajeObtenido;
    private boolean total;

    public FilaComparativaDTO(String nombreCompetencia, double puntajeRequerido, double puntajeObtenido) {
        this(nombreCompetencia, puntajeRequerido, puntajeObtenido, false);
    }

    /** Obtenido − Requerido (positivo si supera lo pedido). */
    public double getDiferencia() {
        return puntajeObtenido - puntajeRequerido;
    }

    /** Tilde verde si Obtenido >= Requerido, si no cruz roja. */
    public boolean isCumple() {
        return puntajeObtenido >= puntajeRequerido;
    }
}
