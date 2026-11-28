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
@Table(name = "BLOQUE_CUESTIONARIO",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idCuestionario", "numeroBloque"}))
public class BloqueCuestionario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idBloqueCuestionario")
    private int idBloqueCuestionario;

    @Column(name = "numeroBloque", nullable = false)
    private int numeroBloque;

    @Column(name = "estaCompleto", nullable = false)
    private boolean estaCompleto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCuestionario", nullable = false)
    private Cuestionario cuestionario;

    @OneToMany(mappedBy = "bloqueCuestionario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("orden")
    private List<BloquePregunta> preguntas = new ArrayList<>();

    public BloqueCuestionario(int numeroBloque, Cuestionario cuestionario) {
        this.numeroBloque = numeroBloque;
        this.cuestionario = cuestionario;
        cuestionario.getBloques().add(this);
    }

    @Transient
    public int getCantidadPreguntas() {
        return preguntas.size();
    }

    //true si todas las preguntas del bloque tienen respuesta
    public boolean validarBloqueRespondido() {
        return !preguntas.isEmpty() && preguntas.stream().allMatch(bp -> bp.getRespuesta() != null);
    }
}
