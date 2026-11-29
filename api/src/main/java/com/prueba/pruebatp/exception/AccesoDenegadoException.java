package com.prueba.pruebatp.exception;


/**
* El rol del token no tiene permitido usar esta ruta (es lanzado por el interceptor). Arroja 403.
 * */
public class AccesoDenegadoException extends NegocioException {
    public AccesoDenegadoException(String message) {
        super(message);
    }
}
