package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* clase asociativa de Puesto y Competencia */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "PUESTO_COMPETENCIA",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idPuesto", "idCompetencia"}))
public class PuestoCompetencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPuestoCompetencia")
    private int idPuestoCompetencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPuesto", nullable = false)
    private Puesto puesto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCompetencia", nullable = false)
    private Competencia competencia;

    @Column(name = "puntajeMinimo", nullable = false)
    private double puntajeMinimo;

    public PuestoCompetencia(Puesto puesto, Competencia competencia, double puntajeMinimo) {
        this.puesto = puesto;
        this.competencia = competencia;
        this.puntajeMinimo = puntajeMinimo;
    }
}
