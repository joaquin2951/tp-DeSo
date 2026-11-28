package com.prueba.pruebatp.exception;

/** Los datos no cumplen una regla de negocio (por ejemplo, ponderaciones que no suman 10). Se responde con 400. */
public class ValidacionNegocioException extends NegocioException {

    public ValidacionNegocioException(String mensaje) {
        super(mensaje);
    }
}
