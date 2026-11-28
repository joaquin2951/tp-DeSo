package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "RESULTADO_FACTOR",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idCuestionario", "idFactor"}))
public class ResultadoFactor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idResultadoFactor")
    private int idResultadoFactor;

    @Column(name = "puntajeObtenido", nullable = false)
    private double puntajeObtenido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCuestionario", nullable = false)
    private Cuestionario cuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idFactor", nullable = false)
    private Factor factor;


    public ResultadoFactor(Cuestionario cuestionario, Factor factor, double puntajeObtenido) {
        this.cuestionario = cuestionario;
        this.factor = factor;
        this.puntajeObtenido = puntajeObtenido;
        cuestionario.getResultadosFactor().add(this);
    }
}
