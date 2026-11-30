package com.prueba.pruebatp.seguridad;

import com.prueba.pruebatp.enums.TipoDeLogueo;

/**
 * Es lo que viaja dentro del token. Nos dice quien es el usuario y con que rol ingresa.
 *
 * @param rol            CONSULTOR o CANDIDATO
 * @param id             idUsuario del consultor, o legajo del candidato
 * @param idCuestionario cuestionario con el que ingresó el candidato; {@code null} para el consultor
 * @param nombre         nombre, para mostrar en el frontend
 * @param apellido       apellido, para mostrar en el frontend
 */
public record DatosDeSesion(TipoDeLogueo rol, int id, Integer idCuestionario, String nombre, String apellido) {
}
