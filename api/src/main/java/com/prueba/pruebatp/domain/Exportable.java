package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;

import java.util.List;

public interface Exportable {

    /**@param datos candidatos con sus claves de acceso
     * @return contenido del archivo generado en bytes
     */
    byte[] exportarListaCandidatos(List<ClavesCandidatoDTO> datos);
}
