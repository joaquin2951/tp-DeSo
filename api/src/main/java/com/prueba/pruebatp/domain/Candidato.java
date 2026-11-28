package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "CANDIDATO")
@PrimaryKeyJoinColumn(name = "idRol")
public class Candidato extends Rol{

    @Column(name = "legajoCandidato", nullable = false, unique = true)
    private int legajoCandidato;

    @OneToMany(mappedBy = "candidato", fetch = FetchType.LAZY)
    private List<Cuestionario> cuestionarios;


    //metodos para simplificar la navegabilidad
    public String getNombreCompleto(){
        return getUsuario().getNombre() + " " + getUsuario().getApellido();
    }

    public String getTipoDocumento(){
        return getUsuario().getTipoDocumento();
    }

    public String getNroDocumento(){
        return getUsuario().getNroDocumento();
    }

}
