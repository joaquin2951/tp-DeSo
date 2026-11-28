package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "ROL")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Rol {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idRol")
    private int idRol;

    @Column(name = "fechaAsignacion", nullable = false)
    private LocalDate fechaAsignacion;

    @Column(name = "estaActivo", nullable = false)
    private boolean estaActivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idUsuario", nullable = false)
    private Usuario usuario;
}
