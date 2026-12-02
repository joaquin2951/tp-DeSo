package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.exception.CuestionarioNoDisponibleException;

import java.time.LocalDateTime;

/**
 * Acá aplicamos el Patrón State: con el comportamiento de un {@link Cuestionario} según su estado.
 * Cada estado es una subclase que sobrescribe solo las acciones que permite. Por defecto, toda acción lanza
 * {@link CuestionarioNoDisponibleException}: si un estado no la sobrescribe, no está permitida.
 * Los estados no guardan datos (el estado real es la columna {@code estado} del cuestionario), así que hay una
 * sola instancia de cada uno.
 */
public abstract class EstadoDeCuestionario {

    static final String MSG_NO_DISPONIBLE = "El cuestionario no está disponible para completarse";


    public void controlarAccesos(Cuestionario cuestionario, LocalDateTime ahora) {
        throw new CuestionarioNoDisponibleException(MSG_NO_DISPONIBLE);
    }

    public boolean registrarIngreso(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                    LocalDateTime ahora) {
        throw new CuestionarioNoDisponibleException(MSG_NO_DISPONIBLE);
    }


    public void iniciar(Cuestionario cuestionario, LocalDateTime ahora, Runnable armarBloques) {
        throw new CuestionarioNoDisponibleException(MSG_NO_DISPONIBLE);
    }

    public void responderBloque(Cuestionario cuestionario, LocalDateTime ahora) {
        throw new CuestionarioNoDisponibleException(MSG_NO_DISPONIBLE);
    }

    public void finalizar(Cuestionario cuestionario, boolean todosRespondidos, LocalDateTime ahora,
                          Runnable calcularPuntajes) {
        throw new CuestionarioNoDisponibleException(MSG_NO_DISPONIBLE);
    }

    /**
     * si se pasó el tiempo máximo del estado, cierra el cuestionario.
     */
    public boolean vencerSiCorresponde(Cuestionario cuestionario, ConfiguracionSistema configuracion,
                                       LocalDateTime ahora) {
        return false;
    }

    /** Si el cuestionario ya no se puede completar. */
    public abstract boolean estaTerminado();

    /**
     * Fecha que se le informa al candidato cuando el cuestionario ya cerro
     */
    public LocalDateTime fechaDeReferencia(Cuestionario cuestionario, ConfiguracionSistema configuracion) {
        return null;
    }
}
