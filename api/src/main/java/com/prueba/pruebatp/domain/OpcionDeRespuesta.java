package com.prueba.pruebatp.domain;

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
@Table(name = "OPCION_DE_RESPUESTA")
public class OpcionDeRespuesta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idOpcionDeRespuesta")
    private int idOpcionDeRespuesta;

    @Column(name = "nombre", nullable = false, unique = true)
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "estaActiva", nullable = false)
    private boolean estaActiva = true;

    @OneToMany(mappedBy = "opcionDeRespuesta", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("ordenVisualizacion")
    private List<ItemOpcion> items = new ArrayList<>();

    public OpcionDeRespuesta(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public void agregarItem(ItemOpcion item) {
        items.add(item);
        item.setOpcionDeRespuesta(this);
    }
}
