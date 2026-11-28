package com.prueba.pruebatp.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ITEM_OPCION")
public class ItemOpcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idItemOpcion")
    private int idItemOpcion;

    @Column(name = "ordenVisualizacion", nullable = false)
    private int ordenVisualizacion;

    @Column(name = "descripcion", nullable = false)
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idOpcionDeRespuesta", nullable = false)
    private OpcionDeRespuesta opcionDeRespuesta;

    public ItemOpcion(int ordenVisualizacion, String descripcion) {
        this.ordenVisualizacion = ordenVisualizacion;
        this.descripcion = descripcion;
    }
}
