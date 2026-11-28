package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.enums.EstadoCuestionario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "CUESTIONARIO")
public class Cuestionario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCuestionario")
    private int idCuestionario;

    @Column(name = "claveAcceso", unique = true, nullable = false)
    private String claveAcceso;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoCuestionario estado;

    @Column(name = "fechaCreacion", nullable = false)
    private LocalDate fechaCreacion = LocalDate.now();

    @Column(name = "horaCreacion", nullable = false)
    private LocalTime horaCreacion = LocalTime.now();

    @Column(name = "fechaFinalizacion")
    private LocalDate fechaFinalizacion;

    @Column(name = "horaFinalizacion")
    private LocalTime horaFinalizacion;

    @Column(name = "fechaHoraInicio")
    private LocalDateTime fechaHoraInicio;

    @Column(name = "fechaHoraUltimoIngreso")
    private LocalDateTime fechaHoraUltimoIngreso;

    @Column(name = "fechaHoraCambioEstado")
    private LocalDateTime fechaHoraCambioEstado = LocalDateTime.now();

    @Column(name = "cantidadAccesos", nullable = false)
    private int cantidadAccesos;

    @Column(name = "accesosPermitidos", nullable = false)
    private int accesosPermitidos;

    @Column(name = "tiempoMaximoMinutos", nullable = false)
    private int tiempoMaximoMinutos;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idEvaluacion", nullable = false)
    private Evaluacion evaluacion;

    // Candidato extiende Rol (JOINED): la FK apunta a la clave primaria de CANDIDATO
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idCandidato", nullable = false)
    private Candidato candidato;

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("numeroBloque")
    private List<BloqueCuestionario> bloques = new ArrayList<>();

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ResultadoFactor> resultadosFactor = new ArrayList<>();

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<>();

    public Cuestionario(String claveAcceso, EstadoCuestionario estado, Candidato candidato,
                        Evaluacion evaluacion, int accesosPermitidos, int tiempoMaximoMinutos) {
        this.claveAcceso = claveAcceso;
        this.estado = estado;
        this.candidato = candidato;
        this.accesosPermitidos = accesosPermitidos;
        this.tiempoMaximoMinutos = tiempoMaximoMinutos;
        evaluacion.agregarCuestionario(this);
    }

    // Cambia el estado y registra el momento del cambio
    public void actualizarEstado(EstadoCuestionario nuevoEstado) {
        this.estado = nuevoEstado;
        this.fechaHoraCambioEstado = LocalDateTime.now();
    }
}
