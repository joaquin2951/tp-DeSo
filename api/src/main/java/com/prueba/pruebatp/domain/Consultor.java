package com.prueba.pruebatp.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "CONSULTOR")
@PrimaryKeyJoinColumn(name = "idRol")
public class Consultor extends Rol{

    @Column(name = "legajoConsultor", nullable = false, unique = true)
    private int legajoConsultor;

    public String getNombreCompleto() {
        return getUsuario().getNombre() + " " + getUsuario().getApellido();
    }

    public String getNombreUsuario() {
        return getUsuario().getNombreUsuario();
    }

}
