package com.prueba.pruebatp.domain;

import java.time.LocalDateTime;

/** SIN_CONTESTAR: el candidato no empezó el cuestionario dentro del tiempo permitido. */
public final class EstadoSinContestar extends EstadoTerminado {

    public static final EstadoSinContestar INSTANCIA = new EstadoSinContestar();

    private EstadoSinContestar() {
    }

    /** Hasta cuándo tenía para empezarlo. */
    @Override
    public LocalDateTime fechaDeReferencia(Cuestionario cuestionario, ConfiguracionSistema configuracion) {
        return cuestionario.fechaHoraCreacion().plusHours(configuracion.getTiempoMaximoActivoHoras());
    }
}
