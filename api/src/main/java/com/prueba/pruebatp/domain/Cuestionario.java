package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.enums.EstadoCuestionario;
import jakarta.persistence.*;
import lombok.AccessLevel;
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

    //el estado solo lo cambian las clases del patrón State
    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    @Setter(AccessLevel.NONE)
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

    //Aplicamos el Patron State: cada acción la resuelve el objeto del estado actual

    private EstadoDeCuestionario comportamiento() {
        return switch (estado) {
            case ACTIVO -> EstadoActivo.INSTANCIA;
            case EN_PROCESO -> EstadoEnProceso.INSTANCIA;
            case COMPLETO -> EstadoCompleto.INSTANCIA;
            case INCOMPLETO -> EstadoIncompleto.INSTANCIA;
            case SIN_CONTESTAR -> EstadoSinContestar.INSTANCIA;
        };
    }

    /** Login del candidato: si ya usó todos sus accesos, pasa a INCOMPLETO y lanza LimiteDeAccesosException */
    public void controlarAccesos(LocalDateTime ahora) {
        comportamiento().controlarAccesos(this, ahora);
    }

    /** Ingreso a las instrucciones: lo cierra si se venció o registra el acceso. Devuelve si se venció */
    public boolean registrarIngreso(ConfiguracionSistema configuracion, LocalDateTime ahora) {
        return comportamiento().registrarIngreso(this, configuracion, ahora);
    }

    /** Comenzar o retomar */
    public void iniciar(LocalDateTime ahora, Runnable armarBloques) {
        comportamiento().iniciar(this, ahora, armarBloques);
    }

    /** Controla que se pueda guardar un bloque ahora */
    public void responderBloque(LocalDateTime ahora) {
        comportamiento().responderBloque(this, ahora);
    }

    /** Cierra el cuestionario: COMPLETO o INCOMPLETO */
    public void finalizar(boolean todosRespondidos, LocalDateTime ahora, Runnable calcularPuntajes) {
        comportamiento().finalizar(this, todosRespondidos, ahora, calcularPuntajes);
    }

    /** lo cierra si se pasó el tiempo máximo de su estado. Devuelve si cambió. */
    public boolean vencerSiCorresponde(ConfiguracionSistema configuracion, LocalDateTime ahora) {
        return comportamiento().vencerSiCorresponde(this, configuracion, ahora);
    }

    /** Si ya no se puede completar (COMPLETO, INCOMPLETO o SIN_CONTESTAR). */
    public boolean estaTerminado() {
        return comportamiento().estaTerminado();
    }

    /** Fecha que se le informa al candidato si el cuestionario ya cerró (ver {@link EstadoDeCuestionario}). */
    public LocalDateTime fechaDeReferencia(ConfiguracionSistema configuracion) {
        return comportamiento().fechaDeReferencia(this, configuracion);
    }

    /** Fecha y hora de creación juntas. */
    public LocalDateTime fechaHoraCreacion() {
        return LocalDateTime.of(fechaCreacion, horaCreacion);
    }


    /** Cambia el estado y registra el momento del cambio */
    void cambiarEstado(EstadoCuestionario nuevoEstado, LocalDateTime ahora) {
        this.estado = nuevoEstado;
        this.fechaHoraCambioEstado = ahora;
    }

    void registrarAcceso(LocalDateTime ahora) {
        this.cantidadAccesos++;
        this.fechaHoraUltimoIngreso = ahora;
    }

    void registrarInicio(LocalDateTime ahora) {
        this.fechaHoraInicio = ahora;
    }

    void registrarFinalizacion(LocalDateTime ahora) {
        this.fechaFinalizacion = ahora.toLocalDate();
        this.horaFinalizacion = ahora.toLocalTime();
    }
}
