package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "RESULTADO_COMPETENCIA",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idCuestionario", "idCompetencia"}))
public class ResultadoCompetencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idResultadoCompetencia")
    private int idResultadoCompetencia;

    @Column(name = "puntajeObtenido", nullable = false)
    private double puntajeObtenido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCuestionario", nullable = false)
    private Cuestionario cuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCompetencia", nullable = false)
    private Competencia competencia;


    public ResultadoCompetencia(Cuestionario cuestionario, Competencia competencia, double puntajeObtenido) {
        this.cuestionario = cuestionario;
        this.competencia = competencia;
        this.puntajeObtenido = puntajeObtenido;
        cuestionario.getResultadosCompetencia().add(this);
    }
}
