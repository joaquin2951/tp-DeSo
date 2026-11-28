package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "USUARIO")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idUsuario")
    private int idUsuario;

    @Column(name = "nombreUsuario", unique = true)
    private String nombreUsuario;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "apellido", nullable = false)
    private String apellido;

    @Column(name = "tipoDocumento")
    private String tipoDocumento;

    @Column (name = "nroDocumento")
    private String nroDocumento;

    @Column (name = "fechaNacimiento")
    private Date fechaNacimiento;

    @Column (name = "genero", length = 1)
    private char genero;

    @Column (name = "nacionalidad")
    private String nacionalidad;

    @Column (name = "email")
    private String email;

    //viene en el archivo de importación de candidatos
    @Column (name = "escolaridad")
    private String escolaridad;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Rol> roles = new ArrayList<Rol>();

}
