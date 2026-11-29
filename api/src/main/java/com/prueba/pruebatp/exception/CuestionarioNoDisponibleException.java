package com.prueba.pruebatp.exception;


/**
 * El candidato no tiene un cuestionario activo, o el cuestionario ya terminó o se venció. Arroja 409.
 * */
public class CuestionarioNoDisponibleException extends NegocioException {
    public CuestionarioNoDisponibleException(String message) {
        super(message);
    }
}
