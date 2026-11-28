package com.prueba.pruebatp.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OpcionDeRespuestaDTO {
    private int idOpcionDeRespuesta;
    private String nombre;
    private String descripcion;
    private List<ItemOpcionDTO> items = new ArrayList<>();
    /** Preguntas activas que usan esta opción de respuesta. */
    private int cantidadPreguntas;
    /** true si alguna pregunta (activa o no) usa sus ítems: no se pueden agregar, quitar ni reordenar. */
    private boolean estructuraBloqueada;

    public OpcionDeRespuestaDTO(int idOpcionDeRespuesta, String nombre, String descripcion, List<ItemOpcionDTO> items) {
        this(idOpcionDeRespuesta, nombre, descripcion, items, 0, false);
    }
}
