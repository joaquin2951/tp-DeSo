package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* Pregunta asignada a un bloque de un cuestionario, con su orden y (cuando existe) la respuesta */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "BLOQUE_PREGUNTA",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idBloqueCuestionario", "idPregunta"}))
public class BloquePregunta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idBloquePregunta")
    private int idBloquePregunta;

    @Column(name = "orden", nullable = false)
    private int orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idBloqueCuestionario", nullable = false)
    private BloqueCuestionario bloqueCuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPregunta", nullable = false)
    private Pregunta pregunta;

    // null hasta que el candidato responde
    @OneToOne(mappedBy = "bloquePregunta", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private RespuestaCandidato respuesta;

    public BloquePregunta(int orden, BloqueCuestionario bloqueCuestionario, Pregunta pregunta) {
        this.orden = orden;
        this.bloqueCuestionario = bloqueCuestionario;
        this.pregunta = pregunta;
        bloqueCuestionario.getPreguntas().add(this);
    }
}
