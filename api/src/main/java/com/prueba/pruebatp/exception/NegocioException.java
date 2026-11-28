package com.prueba.pruebatp.exception;

/**
 * Base de las excepciones de reglas de negocio que lanzan los gestores.
 * <p>
 * Los gestores no conocen HTTP: cada subclase representa un tipo de problema y el
 * {@link com.prueba.pruebatp.controller.ManejadorGlobalDeExcepciones} decide qué código de respuesta le corresponde.
 */
public abstract class NegocioException extends RuntimeException {

    protected NegocioException(String mensaje) {
        super(mensaje);
    }
}
