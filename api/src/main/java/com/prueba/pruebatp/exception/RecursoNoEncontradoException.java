package com.prueba.pruebatp.exception;

/** No existe el registro buscado (por ejemplo, una competencia con ese código). Se responde con 404. */
public class RecursoNoEncontradoException extends NegocioException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
