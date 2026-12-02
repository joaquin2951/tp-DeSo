package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.CuestionarioNoDisponibleException;

import java.time.LocalDateTime;

/**
 * EN_PROCESO: el candidato empezó el cuestionario. Vence si pasan más minutos que {@code tiempoMaximoMinutos}
 * desde que lo empezó: pasa a INCOMPLETO.
 */
public final class EstadoEnProceso extends EstadoVigente {

    public static final EstadoEnProceso INSTANCIA = new EstadoEnProceso();

    static final String MSG_TIEMPO_TERMINADO = "Se terminó el tiempo para completar el cuestionario";

    private EstadoEnProceso() {
    }

    @Override
    protected boolean estaVencido(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                  LocalDateTime ahora) {
        return tiempoAgotado(cuestionario, ahora);
    }

    @Override
    protected EstadoCuestionario estadoAlVencer() {
        return EstadoCuestionario.INCOMPLETO;
    }


    @Override
    public void iniciar(Cuestionario cuestionario, LocalDateTime ahora, Runnable armarBloques) {
        controlarTiempo(cuestionario, ahora);
    }


    @Override
    public void responderBloque(Cuestionario cuestionario, LocalDateTime ahora) {
        controlarTiempo(cuestionario, ahora);
    }

    @Override
    public void finalizar(Cuestionario cuestionario, boolean todosRespondidos, LocalDateTime ahora,
                          Runnable calcularPuntajes) {
        if (todosRespondidos) {
            calcularPuntajes.run();
            cuestionario.cambiarEstado(EstadoCuestionario.COMPLETO, ahora);
        } else {
            cuestionario.cambiarEstado(EstadoCuestionario.INCOMPLETO, ahora);
        }
        cuestionario.registrarFinalizacion(ahora);
    }

    private static boolean tiempoAgotado(Cuestionario cuestionario, LocalDateTime ahora) {
        return cuestionario.getFechaHoraInicio() != null
                && cuestionario.getFechaHoraInicio()
                .plusMinutes(cuestionario.getTiempoMaximoMinutos())
                .isBefore(ahora);
    }

    private void controlarTiempo(Cuestionario cuestionario, LocalDateTime ahora) {
        if (tiempoAgotado(cuestionario, ahora)) {
            cuestionario.cambiarEstado(EstadoCuestionario.INCOMPLETO, ahora);
            throw new CuestionarioNoDisponibleException(MSG_TIEMPO_TERMINADO);
        }
    }
}
