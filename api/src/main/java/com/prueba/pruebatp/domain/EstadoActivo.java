package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.CuestionarioNoDisponibleException;

import java.time.LocalDateTime;

/**
 * ACTIVO: el cuestionario se generó y el candidato todavía no lo empezó
 */
public final class EstadoActivo extends EstadoVigente {

    public static final EstadoActivo INSTANCIA = new EstadoActivo();

    private EstadoActivo() {
    }

    @Override
    protected boolean estaVencido(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                  LocalDateTime ahora) {
        return cuestionario.fechaHoraCreacion()
                .plusHours(configuracion.getTiempoMaximoActivoHoras())
                .isBefore(ahora);
    }

    @Override
    protected EstadoCuestionario estadoAlVencer() {
        return EstadoCuestionario.SIN_CONTESTAR;
    }

    /** Primera vez arma los bloques y pasa a EN_PROCESO. */
    @Override
    public void iniciar(Cuestionario cuestionario, LocalDateTime ahora, Runnable armarBloques) {
        armarBloques.run();
        cuestionario.cambiarEstado(EstadoCuestionario.EN_PROCESO, ahora);
        cuestionario.registrarInicio(ahora);
    }

    @Override
    public void responderBloque(Cuestionario cuestionario, LocalDateTime ahora) {
        throw new CuestionarioNoDisponibleException("El cuestionario todavía no se inició");
    }

    /** Si se cierra sin haberlo empezado, no tiene respuestas: queda INCOMPLETO. */
    @Override
    public void finalizar(Cuestionario cuestionario, boolean todosRespondidos, LocalDateTime ahora,
                          Runnable calcularPuntajes) {
        cuestionario.cambiarEstado(EstadoCuestionario.INCOMPLETO, ahora);
        cuestionario.registrarFinalizacion(ahora);
    }
}
