package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "OPCION")
public class Opcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idOpcion")
    private int idOpcion;

    @Column(name = "estaActiva", nullable = false)
    private boolean estaActiva = true;

    @Column(name = "ponderacion", nullable = false)
    private double ponderacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPregunta", nullable = false)
    private Pregunta pregunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idItemOpcion", nullable = false)
    private ItemOpcion itemOpcion;

    // Se agrega a la pregunta
    public Opcion(Pregunta pregunta, ItemOpcion itemOpcion, double ponderacion) {
        this.itemOpcion = itemOpcion;
        this.ponderacion = ponderacion;
        pregunta.agregarOpcion(this);
    }
}
