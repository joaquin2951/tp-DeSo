package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;

import java.util.List;

public interface Exportable {
    /** @param ruta ruta completa del archivo a generar */
    void exportarListaCandidatos(List<ClavesCandidatoDTO> datos, String ruta);
}
