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
@Table(name = "PREGUNTA")
public class Pregunta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPregunta")
    private int idPregunta;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    // texto que ve el candidato
    @Column(name = "pregunta", nullable = false, length = 500)
    private String pregunta;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "estaActiva", nullable = false)
    private boolean estaActiva = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idFactor", nullable = false)
    private Factor factor;

    //las opciones se persisten junto con la pregunta
    @OneToMany(mappedBy = "pregunta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("idOpcion")
    private List<Opcion> opciones = new ArrayList<>();

    public Pregunta(String nombre, String pregunta, String descripcion, Factor factor) {
        this.nombre = nombre;
        this.pregunta = pregunta;
        this.descripcion = descripcion;
        this.factor = factor;
    }

    public void agregarOpcion(Opcion opcion) {
        opciones.add(opcion);
        opcion.setPregunta(this);
    }
}
