package com.prueba.pruebatp.domain;

/** COMPLETO: el candidato respondió todos los bloques y el cuestionario tiene sus puntajes calculados */
public final class EstadoCompleto extends EstadoTerminado {

    public static final EstadoCompleto INSTANCIA = new EstadoCompleto();

    private EstadoCompleto() {
    }
}
