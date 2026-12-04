package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.ArchivoGenerado;

/**
 * Un reporte que el sistema puede emitir.
 */
public interface Reportable {

    /** Genera el reporte y lo devuelve como archivo para descargar */
    ArchivoGenerado emitirReporte();
}
