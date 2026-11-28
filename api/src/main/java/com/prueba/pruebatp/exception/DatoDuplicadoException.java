package com.prueba.pruebatp.exception;

/** Ya existe un registro con ese código o nombre. Se responde con 409. */
public class DatoDuplicadoException extends NegocioException {

    public DatoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
