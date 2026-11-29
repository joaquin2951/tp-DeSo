package com.prueba.pruebatp.exception;

/**
 * El pedido no tiene token, o tiene el token vencido, o la firma es inválida. Arroja 401.
 * */
public class NoAutenticadoException extends NegocioException {
    public NoAutenticadoException(String message) {
        super(message);
    }
}
