package com.prueba.pruebatp.DTO;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** estadística de la importación de candidatos. */
@Data
@NoArgsConstructor
public class ResultadoImportacionDTO {
    private int creados;
    private int actualizados;
    private int eliminados;
    /** Filas válidas que no cambiaron nada (mismos datos, o "Eliminado" de un candidato que no existe). */
    private int sinCambios;
    /** Filas que no se pudieron importar, con el número de fila y el motivo. */
    private List<String> errores = new ArrayList<>();
}
