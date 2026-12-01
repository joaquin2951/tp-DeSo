package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICompetenciaDAO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.enums.TipoCompetencia;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.EntidadEnUsoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestión de competencias (alta, modificación, baja y búsqueda). */
@Service
public class GestorDeCompetencias {

    private final ICompetenciaDAO competenciaDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Autowired
    public GestorDeCompetencias(ICompetenciaDAO competenciaDAO, GestorDeAuditoria gestorDeAuditoria) {
        this.competenciaDAO = competenciaDAO;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    /** nombre "" devuelve todas (activas e inactivas) */
    @Transactional(readOnly = true)
    public List<Competencia> buscarCompetencias(String nombre) {
        return competenciaDAO.buscarPorNombre(nombre);
    }

    /** Para la pantalla de gestión: solo las competencias activas. */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> buscarCompetenciasActivas(String nombre) {
        return competenciaDAO.buscarPorNombre(nombre == null ? "" : nombre).stream()
                .filter(Competencia::isEstaActivo)
                .map(c -> new CompetenciaDTO(c.getCodigo(), c.getNombre(), c.getDescripcion(), c.getTipo()))
                .toList();
    }

    @Transactional
    public void altaCompetencia(int codigo, String nombre, String descripcion,
                                        TipoCompetencia tipo, int idUsuario) {
        if (competenciaDAO.buscarPorCodigo(codigo).isPresent()) {
            throw new DatoDuplicadoException("Codigo duplicado: " + codigo);
        }
        if (competenciaDAO.existeNombreActivo(nombre, codigo)) {
            throw new DatoDuplicadoException("Nombre duplicado: " + nombre);
        }
        Competencia nueva = new Competencia(codigo, nombre, descripcion, tipo);
        competenciaDAO.guardar(nueva);
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Competencia", nueva.getIdCompetencia());
    }

    @Transactional
    public void modificarCompetencia(int codigo, String nombre, String descripcion,
                                             TipoCompetencia tipo, int idUsuario) {
        Competencia competencia = obtener(codigo);
        if (competenciaDAO.existeNombreActivo(nombre, codigo)) {
            throw new DatoDuplicadoException("Nombre duplicado: " + nombre);
        }
        competencia.setNombre(nombre);
        competencia.setDescripcion(descripcion);
        competencia.setTipo(tipo);
        competenciaDAO.modificar(competencia);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Competencia", competencia.getIdCompetencia());
    }

    /** Baja lógica. No se permite si la competencia tiene factores activos o la requiere algún puesto activo. */
    @Transactional
    public void bajaCompetencia(int codigo, int idUsuario) {
        Competencia competencia = obtener(codigo);
        //en uso si tiene factores asociados o está asociada a un puesto
        if (competenciaDAO.contarFactoresActivos(codigo) > 0
                || competenciaDAO.contarPuestosActivosQueLaRequieren(codigo) > 0) {
            throw new EntidadEnUsoException("La competencia " + codigo + " está en uso");
        }
        competencia.setEstaActivo(false);
        competenciaDAO.modificar(competencia);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Competencia", competencia.getIdCompetencia());
    }

    /** Se usa entre gestores. */
    @Transactional(readOnly = true)
    public Competencia obtenerCompetencia(int codigo) {
        return obtener(codigo);
    }

    /** Para la API: una competencia por su código. */
    @Transactional(readOnly = true)
    public CompetenciaDTO obtenerCompetenciaDTO(int codigo) {
        Competencia c = obtener(codigo);
        return new CompetenciaDTO(c.getCodigo(), c.getNombre(), c.getDescripcion(), c.getTipo());
    }

    private Competencia obtener(int codigo) {
        return competenciaDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la competencia " + codigo));
    }
}
