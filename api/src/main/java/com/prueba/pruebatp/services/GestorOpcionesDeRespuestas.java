package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IOpcionDeRespuestaDAO;
import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.domain.ItemOpcion;
import com.prueba.pruebatp.domain.OpcionDeRespuesta;
import com.prueba.pruebatp.enums.ResultadoABM;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gestión de opciones de respuesta
 * Mientras alguna pregunta use los ítems de una opción de respuesta, solo se pueden editar sus textos:
 * agregar, quitar o reordenar ítems dejaría inconsistentes las ponderaciones de esas preguntas.
 */
@Service
public class GestorOpcionesDeRespuestas {

    private static final int MINIMO_ITEMS = 2;

    private final IOpcionDeRespuestaDAO opcionDeRespuestaDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Autowired
    public GestorOpcionesDeRespuestas(IOpcionDeRespuestaDAO opcionDeRespuestaDAO,
                                      GestorDeAuditoria gestorDeAuditoria) {
        this.opcionDeRespuestaDAO = opcionDeRespuestaDAO;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    //consultas

    /** nombre "" devuelve todas (activas e inactivas) */
    @Transactional(readOnly = true)
    public List<OpcionDeRespuesta> buscarOpciones(String nombre) {
        return opcionDeRespuestaDAO.buscarPorNombre(nombre);
    }

    @Transactional(readOnly = true)
    public OpcionDeRespuesta obtenerOpcionDeRespuesta(int idOpcionDeRespuesta) {
        return opcionDeRespuestaDAO.buscarPorId(idOpcionDeRespuesta)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe la opción de respuesta " + idOpcionDeRespuesta));
    }

    /** Para la pantalla de gestión: solo las activas, con sus ítems y cuántas preguntas las usan */
    @Transactional(readOnly = true)
    public List<OpcionDeRespuestaDTO> buscarOpcionesActivas(String nombre) {
        return opcionDeRespuestaDAO.buscarPorNombre(nombre == null ? "" : nombre).stream()
                .filter(OpcionDeRespuesta::isEstaActiva)
                .map(this::aDTO)
                .toList();
    }


    // alta, modificación y baja
    @Transactional
    public ResultadoABM altaOpcion(String nombre, String descripcion, List<ItemOpcionDTO> items, int idUsuario) {
        validarItems(items);
        if (opcionDeRespuestaDAO.existeNombre(nombre)) {
            return ResultadoABM.NOMBRE_DUPLICADO;
        }
        OpcionDeRespuesta nueva = new OpcionDeRespuesta(nombre, descripcion);
        int orden = 1;
        for (ItemOpcionDTO dto : items) {
            nueva.agregarItem(new ItemOpcion(orden++, dto.getDescripcion()));
        }
        opcionDeRespuestaDAO.guardar(nueva);
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "OpcionDeRespuesta", nueva.getIdOpcionDeRespuesta());
        return ResultadoABM.OK;
    }

    /**
     * El nombre no se modifica y no se pueden agregar ni quitar ítems: llegan los mismos ítems, con su id.
     * Se puede cambiar su descripción y, si ninguna pregunta usa la opción, también su orden.
     * Devuelve EN_USO si hay preguntas que usan la opción y se intentó reordenar los ítems.
     */
    @Transactional
    public ResultadoABM modificarOpcion(int idOpcionDeRespuesta, String descripcion,
                                        List<ItemOpcionDTO> items, int idUsuario) {
        validarItems(items);
        OpcionDeRespuesta opcion = obtenerOpcionDeRespuesta(idOpcionDeRespuesta);

        Map<Integer, ItemOpcion> existentes = new HashMap<>();
        opcion.getItems().forEach(i -> existentes.put(i.getIdItemOpcion(), i));

        Set<Integer> idsRecibidos = new HashSet<>();
        items.forEach(i -> idsRecibidos.add(i.getIdItemOpcion()));
        if (items.size() != existentes.size() || !idsRecibidos.equals(existentes.keySet())) {
            throw new IllegalArgumentException("En la modificación no se pueden agregar ni quitar ítems");
        }

        boolean bloqueada = opcionDeRespuestaDAO.estaEnUso(idOpcionDeRespuesta);
        if (bloqueada) {
            List<Integer> idsActuales = opcion.getItems().stream()
                    .sorted(Comparator.comparingInt(ItemOpcion::getOrdenVisualizacion))
                    .map(ItemOpcion::getIdItemOpcion).toList();
            List<Integer> idsEntrantes = items.stream().map(ItemOpcionDTO::getIdItemOpcion).toList();
            if (!idsActuales.equals(idsEntrantes)) {
                return ResultadoABM.EN_USO;
            }
        }

        opcion.setDescripcion(descripcion);

        int orden = 1;
        for (ItemOpcionDTO dto : items) {
            ItemOpcion item = existentes.get(dto.getIdItemOpcion());
            item.setDescripcion(dto.getDescripcion());
            item.setOrdenVisualizacion(orden++);
        }

        opcionDeRespuestaDAO.modificar(opcion);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "OpcionDeRespuesta", idOpcionDeRespuesta);
        return ResultadoABM.OK;
    }

    /**
     * Sobre la Baja logica: deja de ofrecerse para preguntas nuevas. No se permite si hay preguntas activas que la usan.
     */
    @Transactional
    public ResultadoABM bajaOpcion(int idOpcionDeRespuesta, int idUsuario) {
        OpcionDeRespuesta opcion = obtenerOpcionDeRespuesta(idOpcionDeRespuesta);
        if (opcionDeRespuestaDAO.contarPreguntasActivas(idOpcionDeRespuesta) > 0) {
            return ResultadoABM.EN_USO;
        }
        opcion.setEstaActiva(false);
        opcionDeRespuestaDAO.modificar(opcion);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "OpcionDeRespuesta", idOpcionDeRespuesta);
        return ResultadoABM.OK;
    }


    private void validarItems(List<ItemOpcionDTO> items) {
        if (items == null || items.size() < MINIMO_ITEMS) {
            throw new IllegalArgumentException("Una opción de respuesta necesita al menos " + MINIMO_ITEMS + " ítems");
        }
        Set<String> descripciones = new HashSet<>();
        for (ItemOpcionDTO i : items) {
            if (i.getDescripcion() == null || i.getDescripcion().isBlank()) {
                throw new IllegalArgumentException("Todos los ítems deben tener descripción");
            }
            if (!descripciones.add(i.getDescripcion().trim().toUpperCase())) {
                throw new IllegalArgumentException("La descripción del ítem " + i.getDescripcion().trim()
                        + " está repetida");
            }
        }
    }

    private OpcionDeRespuestaDTO aDTO(OpcionDeRespuesta o) {
        List<ItemOpcionDTO> items = o.getItems().stream()
                .sorted(Comparator.comparingInt(ItemOpcion::getOrdenVisualizacion))
                .map(i -> new ItemOpcionDTO(i.getIdItemOpcion(), i.getOrdenVisualizacion(), i.getDescripcion()))
                .toList();
        return new OpcionDeRespuestaDTO(o.getIdOpcionDeRespuesta(), o.getNombre(), o.getDescripcion(), items,
                (int) opcionDeRespuestaDAO.contarPreguntasActivas(o.getIdOpcionDeRespuesta()),
                opcionDeRespuestaDAO.estaEnUso(o.getIdOpcionDeRespuesta()));
    }
}
