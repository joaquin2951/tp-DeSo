package com.prueba.pruebatp.exception;

/** El registro está siendo usado y no puede eliminarse o modificarse de esa forma. Se responde con 409. */
public class EntidadEnUsoException extends NegocioException {

    public EntidadEnUsoException(String mensaje) {
        super(mensaje);
    }
}
