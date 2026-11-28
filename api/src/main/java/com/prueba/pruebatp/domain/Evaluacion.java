package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "EVALUACION",
        uniqueConstraints = @UniqueConstraint(columnNames = {"idPuesto", "nroEvaluacion"}))
public class Evaluacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idEvaluacion")
    private int idEvaluacion;

    // numeración correlativa dentro de cada puesto
    @Column(name = "nroEvaluacion", nullable = false)
    private int nroEvaluacion;

    @Column(name = "fechaCreacion", nullable = false)
    private LocalDate fechaCreacion = LocalDate.now();

    @Column(name = "horaCreacion", nullable = false)
    private LocalTime horaCreacion = LocalTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idPuesto", nullable = false)
    private Puesto puesto;

    //los cuestionarios se persisten con la evaluación
    @OneToMany(mappedBy = "evaluacion", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Cuestionario> cuestionarios = new ArrayList<>();

    public Evaluacion(int nroEvaluacion, Puesto puesto) {
        this.nroEvaluacion = nroEvaluacion;
        this.puesto = puesto;
    }

    public void agregarCuestionario(Cuestionario cuestionario) {
        cuestionarios.add(cuestionario);
        cuestionario.setEvaluacion(this);
    }
}
