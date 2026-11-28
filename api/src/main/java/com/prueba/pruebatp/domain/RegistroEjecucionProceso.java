package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * No usamos el REGISTRO_AUDITORIA porque el actor es el Sistema
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "REGISTRO_EJECUCION_PROCESO")
public class RegistroEjecucionProceso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRegistro")
    private int idRegistro;

    @Column(name = "proceso", nullable = false)
    private String proceso;

    // INICIO o FIN
    @Column(name = "accion", nullable = false)
    private String accion;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha = LocalDate.now();

    @Column(name = "hora", nullable = false)
    private LocalTime hora = LocalTime.now();

    // resultado de la ejecución (cantidades actualizadas o el error)
    @Column(name = "detalle", length = 500)
    private String detalle;

    public RegistroEjecucionProceso(String proceso, String accion, String detalle) {
        this.proceso = proceso;
        this.accion = accion;
        this.detalle = detalle;
    }
}
