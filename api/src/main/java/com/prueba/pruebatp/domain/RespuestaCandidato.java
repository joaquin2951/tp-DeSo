package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/* Opción elegida por el candidato para una pregunta de un bloque */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "RESPUESTA_CANDIDATO")
public class RespuestaCandidato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRespuestaCandidato")
    private int idRespuestaCandidato;

    @Column(name = "fechaHoraRespuesta", nullable = false)
    private LocalDateTime fechaHoraRespuesta;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idBloquePregunta", nullable = false, unique = true)
    private BloquePregunta bloquePregunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idOpcion", nullable = false)
    private Opcion opcion;


    public RespuestaCandidato(BloquePregunta bloquePregunta, Opcion opcion, LocalDateTime fechaHoraRespuesta) {
        this.bloquePregunta = bloquePregunta;
        this.opcion = opcion;
        this.fechaHoraRespuesta = fechaHoraRespuesta;
        bloquePregunta.setRespuesta(this);
    }
}
