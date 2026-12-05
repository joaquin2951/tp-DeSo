package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICompetenciaDAO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.domain.Competencia;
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

    /** Se usa entre gestores. nombre "" devuelve todas (activas e inactivas). */
    @Transactional(readOnly = true)
    List<Competencia> buscarCompetencias(String nombre) {
        return competenciaDAO.buscarPorNombre(nombre);
    }

    /** Para la pantalla de gestión: solo las competencias activas. */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> buscarCompetenciasActivas(String nombre) {
        return competenciaDAO.buscarPorNombre(nombre == null ? "" : nombre).stream()
                .filter(Competencia::isEstaActivo)
                .map(this::aDTO)
                .toList();
    }

    @Transactional
    public CompetenciaDTO altaCompetencia(int codigo, String nombre, String descripcion,
                                          TipoCompetencia tipo, int idUsuario) {
        if (competenciaDAO.buscarPorCodigo(codigo).isPresent()) {
            throw new DatoDuplicadoException("Ya existe una competencia con ese código.");
        }
        if (competenciaDAO.existeNombreActivo(nombre, codigo)) {
            throw new DatoDuplicadoException("Ya existe una competencia activa con ese nombre.");
        }
        Competencia nueva = new Competencia(codigo, nombre, descripcion, tipo);
        competenciaDAO.guardar(nueva);
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Competencia", nueva.getIdCompetencia());
        return aDTO(nueva);
    }

    /**
     * @throws RecursoNoEncontradoException si no existe o está dada de baja
     * @throws DatoDuplicadoException       si otra competencia activa ya tiene ese nombre
     */
    @Transactional
    public CompetenciaDTO modificarCompetencia(int codigo, String nombre, String descripcion,
                                               TipoCompetencia tipo, int idUsuario) {
        Competencia competencia = competenciaActiva(codigo);
        if (competenciaDAO.existeNombreActivo(nombre, codigo)) {
            throw new DatoDuplicadoException("Ya existe una competencia activa con ese nombre.");
        }
        competencia.setNombre(nombre);
        competencia.setDescripcion(descripcion);
        competencia.setTipo(tipo);
        competenciaDAO.modificar(competencia);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Competencia", competencia.getIdCompetencia());
        return aDTO(competencia);
    }

    /**
     * Baja lógica. No se permite si la competencia tiene factores activos o la requiere algún puesto activo.
     *
     * @throws RecursoNoEncontradoException si no existe o ya estaba dada de baja
     * @throws EntidadEnUsoException        si tiene factores activos o la requiere un puesto activo
     */
    @Transactional
    public void bajaCompetencia(int codigo, int idUsuario) {
        Competencia competencia = competenciaActiva(codigo);
        //en uso si tiene factores asociados o está asociada a un puesto
        if (competenciaDAO.contarFactoresActivos(codigo) > 0
                || competenciaDAO.contarPuestosActivosQueLaRequieren(codigo) > 0) {
            throw new EntidadEnUsoException("La competencia " + competencia.getNombre()
                    + " está siendo usada en la base de datos y no puede eliminarse");
        }
        competencia.setEstaActivo(false);
        competenciaDAO.modificar(competencia);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Competencia", competencia.getIdCompetencia());
    }

    
    @Transactional(readOnly = true)
    Competencia obtenerCompetencia(int codigo) {
        return obtener(codigo);
    }

    /** Una competencia activa, para cargar el formulario de modificación. */
    @Transactional(readOnly = true)
    public CompetenciaDTO obtenerCompetenciaDTO(int codigo) {
        return aDTO(competenciaActiva(codigo));
    }

    private Competencia obtener(int codigo) {
        return competenciaDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la competencia " + codigo));
    }

    /** Para el usuario, una competencia dada de baja ya no existe (igual que en puestos y factores). */
    private Competencia competenciaActiva(int codigo) {
        Competencia competencia = obtener(codigo);
        if (!competencia.isEstaActivo()) {
            throw new RecursoNoEncontradoException("La competencia " + codigo + " está dada de baja");
        }
        return competencia;
    }

    private CompetenciaDTO aDTO(Competencia c) {
        return new CompetenciaDTO(c.getCodigo(), c.getNombre(), c.getDescripcion(), c.getTipo());
    }
}
