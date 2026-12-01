package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IFactorDAO;
import com.prueba.pruebatp.DAO.IPreguntaDAO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.Pregunta;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Los factores activos de una competencia siempre tienen números de orden consecutivos (1, 2, 3...):
 * al dar de alta, mover o dar de baja un factor, los demás se renumeran.
 */
@Service
public class GestorDeFactores {

    // valores de paso para renumerar sin chocar con la restricción de unicidad (competencia, nroOrden)
    private static final int ORDEN_TEMPORAL = 1_000_000;

    private final IFactorDAO factorDAO;
    private final IPreguntaDAO preguntaDAO;
    private final GestorDeCompetencias gestorDeCompetencias;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Autowired
    public GestorDeFactores(IFactorDAO factorDAO,
                            IPreguntaDAO preguntaDAO,
                            GestorDeCompetencias gestorDeCompetencias,
                            GestorDeAuditoria gestorDeAuditoria) {
        this.factorDAO = factorDAO;
        this.preguntaDAO = preguntaDAO;
        this.gestorDeCompetencias = gestorDeCompetencias;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    // ---- Consultas entre gestores (sin public: el controller no las ve) ----

    /** Lo usa GestorDePreguntas. */
    @Transactional(readOnly = true)
    Factor obtenerFactor(int codigoFactor) {
        return factorDAO.buscarPorCodigo(codigoFactor)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el factor " + codigoFactor));
    }

    /** Lo usan GestorDePreguntas, GestorDeCuestionario y GestorDeEvaluaciones. */
    @Transactional(readOnly = true)
    List<Factor> buscarFactoresPorCompetencia(int codigoCompetencia) {
        return factorDAO.buscarPorCompetencia(codigoCompetencia);
    }

    // ---- Para el controller ----

    /** Solo factores activos de competencias activas. Los códigos en 0 no filtran. */
    @Transactional(readOnly = true)
    public List<FactorDTO> buscarFactoresActivos(int codigoCompetencia, int codigoFactor) {
        return factorDAO.buscarActivosPorFiltros(codigoCompetencia, codigoFactor).stream()
                .map(this::aDTO)
                .toList();
    }

    /** Números de orden que se pueden elegir: en un alta hay uno más que los factores activos. */
    @Transactional(readOnly = true)
    public List<Integer> obtenerOrdenesPosibles(int codigoCompetencia, boolean esAlta) {
        int activos = activosDe(codigoCompetencia).size();
        return IntStream.rangeClosed(1, esAlta ? activos + 1 : activos).boxed().toList();
    }


    @Transactional
    public FactorDTO altaFactor(int codigo, String nombre, String descripcion,
                                int codigoCompetencia, int nroOrden, int idUsuario) {
        if (factorDAO.buscarPorCodigo(codigo).isPresent()) {
            throw new DatoDuplicadoException("Ya existe un factor con ese código.");
        }
        Competencia competencia = gestorDeCompetencias.obtenerCompetencia(codigoCompetencia);
        if (!competencia.isEstaActivo()) {
            throw new ValidacionNegocioException("La competencia " + competencia.getNombre() + " está dada de baja");
        }
        if (factorDAO.existeNombreActivoEnCompetencia(nombre, codigoCompetencia, codigo)) {
            throw new DatoDuplicadoException("Ya existe un factor activo con ese nombre en la competencia.");
        }
        List<Factor> activos = activosDe(codigoCompetencia);
        if (nroOrden < 1 || nroOrden > activos.size() + 1) {
            throw new ValidacionNegocioException("Número de orden inválido: " + nroOrden);
        }

        Factor nuevo = new Factor(codigo, nombre, descripcion, ORDEN_TEMPORAL - 1);
        nuevo.setCompetencia(competencia);
        factorDAO.guardar(nuevo);

        activos.add(nroOrden - 1, nuevo);
        renumerar(activos);
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Factor", nuevo.getIdFactor());
        return aDTO(nuevo);
    }

    /** La competencia de un factor no se puede cambiar: los resultados ya obtenidos quedarían inconsistentes. */
    @Transactional
    public FactorDTO modificarFactor(int codigo, String nombre, String descripcion, int nroOrden, int idUsuario) {
        Factor factor = factorActivo(codigo);
        int codigoCompetencia = factor.getCompetencia().getCodigo();
        if (factorDAO.existeNombreActivoEnCompetencia(nombre, codigoCompetencia, codigo)) {
            throw new DatoDuplicadoException("Ya existe un factor activo con ese nombre en la competencia.");
        }
        List<Factor> activos = activosDe(codigoCompetencia);
        if (nroOrden < 1 || nroOrden > activos.size()) {
            throw new ValidacionNegocioException("Número de orden inválido: " + nroOrden);
        }

        factor.setNombre(nombre);
        factor.setDescripcion(descripcion);
        if (factor.getNroOrden() != nroOrden) {
            activos.remove(factor);
            activos.add(nroOrden - 1, factor);
            renumerar(activos);
        }
        factorDAO.modificar(factor);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Factor", factor.getIdFactor());
        return aDTO(factor);
    }

    /**
     * Baja lógica del factor y de sus preguntas activas (se conservan para los cuestionarios ya armados).
     * Libera su número de orden y renumera los factores que quedan.
     */
    @Transactional
    public void bajaFactor(int codigo, int idUsuario) {
        Factor factor = factorActivo(codigo);
        int codigoCompetencia = factor.getCompetencia().getCodigo();

        for (Pregunta pregunta : preguntaDAO.buscarPorFactor(codigo)) {
            pregunta.setEstaActiva(false);
            preguntaDAO.modificar(pregunta);
            gestorDeAuditoria.registrar(idUsuario, "BAJA", "Pregunta", pregunta.getIdPregunta());
        }

        factor.setEstaActivo(false);
        factor.setNroOrden(-factor.getIdFactor()); // libera el orden (único por competencia)
        factorDAO.modificar(factor);
        factorDAO.flush();

        renumerar(activosDe(codigoCompetencia));
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Factor", factor.getIdFactor());
    }


    /** Para el usuario, un factor dado de baja ya no existe. */
    private Factor factorActivo(int codigo) {
        Factor factor = obtenerFactor(codigo);
        if (!factor.isEstaActivo()) {
            throw new RecursoNoEncontradoException("El factor " + codigo + " está dado de baja");
        }
        return factor;
    }

    private List<Factor> activosDe(int codigoCompetencia) {
        List<Factor> activos = new ArrayList<>();
        for (Factor f : factorDAO.buscarPorCompetencia(codigoCompetencia)) {
            if (f.isEstaActivo()) {
                activos.add(f);
            }
        }
        return activos;
    }

    // Deja la lista con órdenes 1..n, pasando por valores temporales para no violar la unicidad
    private void renumerar(List<Factor> ordenados) {
        for (int i = 0; i < ordenados.size(); i++) {
            ordenados.get(i).setNroOrden(ORDEN_TEMPORAL + i + 1);
        }
        factorDAO.flush();
        for (int i = 0; i < ordenados.size(); i++) {
            ordenados.get(i).setNroOrden(i + 1);
        }
        factorDAO.flush();
    }

    private FactorDTO aDTO(Factor f) {
        Competencia competencia = f.getCompetencia();
        return new FactorDTO(f.getCodigo(), f.getNombre(), f.getDescripcion(),
                competencia.getNombre(), competencia.getCodigo(), f.getNroOrden(),
                preguntaDAO.buscarPorFactor(f.getCodigo()).size());
    }
}