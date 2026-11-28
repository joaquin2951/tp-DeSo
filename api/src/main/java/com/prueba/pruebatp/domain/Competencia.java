package com.prueba.pruebatp.domain;

import com.prueba.pruebatp.enums.TipoCompetencia;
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
@Table(name = "COMPETENCIA")
public class Competencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idCompetencia")
    private int idCompetencia;

    @Column(name = "codigo", nullable = false, unique = true)
    private int codigo;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "estaActivo", nullable = false)
    private boolean estaActivo = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoCompetencia tipo;

    @OneToMany(mappedBy = "competencia", fetch = FetchType.LAZY)
    private List<PuestoCompetencia> puestos = new ArrayList<>();

    @OneToMany(mappedBy = "competencia", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("nroOrden")
    private List<Factor> factores = new ArrayList<>();

    public Competencia(int codigo, String nombre, String descripcion, TipoCompetencia tipo) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.tipo = tipo;
    }

    // sincroniza ambos lados de la relación
    public void agregarFactor(Factor factor) {
        factores.add(factor);
        factor.setCompetencia(this);
    }

    public void removerFactor(Factor factor) {
        factores.remove(factor);
        factor.setCompetencia(null);
    }
}
