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
@Table(name = "PUESTO")
public class Puesto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idPuesto")
    private int idPuesto;

    @Column(name = "codigo", nullable = false, unique = true)
    private int codigo;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "nombreEmpresa", nullable = false)
    private String nombreEmpresa;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "estaActivo", nullable = false)
    private boolean estaActivo = true;

    @OneToMany(mappedBy = "puesto", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<PuestoCompetencia> competenciasRequeridas = new ArrayList<>();

    @OneToMany(mappedBy = "puesto", fetch = FetchType.LAZY)
    private List<Evaluacion> evaluaciones = new ArrayList<>();

    public Puesto(int codigo, String nombre, String nombreEmpresa, String descripcion) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.nombreEmpresa = nombreEmpresa;
        this.descripcion = descripcion;
    }

    public void agregarCompetencia(Competencia competencia, double puntajeMinimo) {
        competenciasRequeridas.add(new PuestoCompetencia(this, competencia, puntajeMinimo));
    }
}
