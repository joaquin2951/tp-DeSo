package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.LimiteDeAccesosException;

import java.time.LocalDateTime;

/**
 * Comportamiento común de ACTIVO y EN_PROCESO: el cuestionario todavía se puede completar, cuenta accesos y
 * vence si se pasa su tiempo máximo. Cada subclase define cuándo vence y a qué estado pasa.
 */
public abstract class EstadoVigente extends EstadoDeCuestionario {

    static final String MSG_LIMITE_ACCESOS =
            "Ha superado la cantidad de accesos permitidos para completar el cuestionario";

    /** Si ya se pasó el tiempo máximo de este estado. */
    protected abstract boolean estaVencido(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                           LocalDateTime ahora);

    /** Estado al que pasa el cuestionario cuando vence. */
    protected abstract EstadoCuestionario estadoAlVencer();

    @Override
    public void controlarAccesos(Cuestionario cuestionario, LocalDateTime ahora) {
        if (cuestionario.getCantidadAccesos() >= cuestionario.getAccesosPermitidos()) {
            cuestionario.cambiarEstado(EstadoCuestionario.INCOMPLETO, ahora);
            throw new LimiteDeAccesosException(MSG_LIMITE_ACCESOS);
        }
    }

    @Override
    public boolean registrarIngreso(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                    LocalDateTime ahora) {
        if (vencerSiCorresponde(cuestionario, configuracion, ahora)) {
            return true;
        }
        cuestionario.registrarAcceso(ahora);
        return false;
    }

    @Override
    public boolean vencerSiCorresponde(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                       LocalDateTime ahora) {
        if (estaVencido(cuestionario, configuracion, ahora)) {
            cuestionario.cambiarEstado(estadoAlVencer(), ahora);
            return true;
        }
        return false;
    }

    @Override
    public boolean estaTerminado() {
        return false;
    }
}
