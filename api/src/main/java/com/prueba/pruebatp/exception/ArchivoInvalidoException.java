package com.prueba.pruebatp.exception;


/**
 * El CSV de la importación falta, está vacío, no se puede leer o NO tiene el encabezado esperado. Arroja 400.*/
public class ArchivoInvalidoException extends NegocioException {
    public ArchivoInvalidoException(String message) {
        super(message);
    }
}
