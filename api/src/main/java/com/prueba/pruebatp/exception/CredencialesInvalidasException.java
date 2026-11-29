package com.prueba.pruebatp.exception;

/**
 * Login fallido de consultor o de candidato. Arroja un error 401.
 * */
public class CredencialesInvalidasException extends NegocioException {
    public CredencialesInvalidasException(String message) {
        super(message);
    }
}
