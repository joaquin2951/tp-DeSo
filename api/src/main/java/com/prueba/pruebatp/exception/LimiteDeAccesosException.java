package com.prueba.pruebatp.exception;


/**
 * El candidato superó la cantidadd de accesos permitidos. Arroja 403.
 * */
public class LimiteDeAccesosException extends NegocioException {
    public LimiteDeAccesosException(String message) {
        super(message);
    }
}
