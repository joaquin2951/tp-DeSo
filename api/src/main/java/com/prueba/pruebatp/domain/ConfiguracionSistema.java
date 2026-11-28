package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* Parámetros del sistema */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "CONFIGURACION_SISTEMA")
public class ConfiguracionSistema {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idConfiguracion")
    private int idConfiguracion;

    @Column(name = "tiempoMaximoCuestionarioMinutos", nullable = false)
    private int tiempoMaximoCuestionarioMinutos;

    @Column(name = "accesosPermitidos", nullable = false)
    private int accesosPermitidos;

    @Column(name = "tiempoMaximoActivoHoras", nullable = false)
    private int tiempoMaximoActivoHoras;

    @Column(name = "preguntasPorBloque", nullable = false)
    private int preguntasPorBloque;

    @Column(name = "textoInstrucciones", length = 1000)
    private String textoInstrucciones;
}
