package com.prueba.pruebatp.domain;

import java.time.LocalDateTime;

/**
 * Comportamiento común de COMPLETO, INCOMPLETO y SIN_CONTESTAR: el cuestionario ya cerró. No se puede ingresar,
 * iniciar ni responder.
 */
public abstract class EstadoTerminado extends EstadoDeCuestionario {

    /** Ya estaba cerrado: no hay nada que hacer. */
    @Override
    public void finalizar(Cuestionario cuestionario, boolean todosRespondidos, LocalDateTime ahora,
                          Runnable calcularPuntajes) {
    }

    @Override
    public boolean estaTerminado() {
        return true;
    }
}
