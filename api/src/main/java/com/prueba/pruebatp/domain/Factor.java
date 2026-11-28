package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "FACTOR",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idCompetencia", "nroOrden"}))
public class Factor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idFactor")
    private int idFactor;

    @Column(name = "codigo", nullable = false, unique = true)
    private int codigo;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "nroOrden", nullable = false)
    private int nroOrden;

    @Column(name = "estaActivo", nullable = false)
    private boolean estaActivo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCompetencia", nullable = false)
    private Competencia competencia;

    @OneToMany(mappedBy = "factor", fetch = FetchType.LAZY)
    private List<Pregunta> preguntas = new ArrayList<>();

    public Factor(int codigo, String nombre, String descripcion, int nroOrden) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.nroOrden = nroOrden;
    }
}
