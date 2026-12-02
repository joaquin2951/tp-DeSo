package com.prueba.pruebatp.domain;

import java.time.LocalDateTime;

/** INCOMPLETO: se terminó el tiempo, se superaron los accesos o se cerró con bloques sin responder. */
public final class EstadoIncompleto extends EstadoTerminado {

    public static final EstadoIncompleto INSTANCIA = new EstadoIncompleto();

    private EstadoIncompleto() {
    }

    /** Cuándo empezó el intento que quedó incompleto. */
    @Override
    public LocalDateTime fechaDeReferencia(Cuestionario cuestionario, ConfiguracionSistema configuracion) {
        return cuestionario.getFechaHoraInicio();
    }
}
