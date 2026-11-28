package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "REGISTRO_AUDITORIA")
public class RegistroAuditoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRegistro")
    private int idRegistro;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha = LocalDate.now();

    @Column(name = "hora", nullable = false)
    private LocalTime hora = LocalTime.now();

    @Column(name = "accion", nullable = false)
    private String accion;

    @Column(name = "entidadAfectada", nullable = false)
    private String entidadAfectada;

    @Column(name = "idEntidadAfectada")
    private Integer idEntidadAfectada;

    // usuario que realizó la acción
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;

    public RegistroAuditoria(Usuario usuario, String accion, String entidadAfectada, Integer idEntidadAfectada) {
        this.usuario = usuario;
        this.accion = accion;
        this.entidadAfectada = entidadAfectada;
        this.idEntidadAfectada = idEntidadAfectada;
    }
}
