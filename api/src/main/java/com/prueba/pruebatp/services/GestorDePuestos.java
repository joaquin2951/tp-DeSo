package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IPuestoDAO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.domain.PuestoCompetencia;
import com.prueba.pruebatp.enums.ResultadoABM;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.EntidadEnUsoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Gestion de puestos y sus competencias requeridas */
@Service
public class GestorDePuestos {

    private static final double PUNTAJE_MAXIMO = 10.0;

    private final IPuestoDAO puestoDAO;
    private final GestorDeCompetencias gestorDeCompetencias;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Autowired
    public GestorDePuestos(IPuestoDAO puestoDAO,
                           GestorDeCompetencias gestorDeCompetencias,
                           GestorDeAuditoria gestorDeAuditoria) {
        this.puestoDAO = puestoDAO;
        this.gestorDeCompetencias = gestorDeCompetencias;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    //consultas entre gestores

    @Transactional(readOnly = true)
    public Puesto buscarPuestoPorCodigo(int codigoPuesto) {
        return puestoDAO.buscarPorCodigo(codigoPuesto)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el puesto " + codigoPuesto));
    }

    /** Los filtros vacíos ("") no filtran. Incluye los puestos dados de baja. */
    @Transactional(readOnly = true)
    public List<Puesto> buscarPuestos(String codigo, String nombre, String empresa) {
        return puestoDAO.buscarPorFiltros(codigo, nombre, empresa);
    }

    /** Solo puestos activos, con sus competencias requeridas. Los filtros vacíos ("") no filtran. */
    @Transactional(readOnly = true)
    public List<PuestoDTO> buscarPuestosActivos(String codigo, String nombre, String empresa) {
        return puestoDAO.buscarPorFiltros(vacioSiNulo(codigo), vacioSiNulo(nombre), vacioSiNulo(empresa)).stream()
                .filter(Puesto::isEstaActivo)
                .map(this::aDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public PuestoDTO obtenerPuestoDTO(int codigo) {
        return aDTO(puestoActivo(codigo));
    }

    @Transactional(readOnly = true)
    public List<String> obtenerEmpresas() {
        return puestoDAO.buscarEmpresasActivas();
    }

    @Transactional(readOnly = true)
    public List<CompetenciaDTO> obtenerCompetencias() {
        return gestorDeCompetencias.buscarCompetenciasActivas("");
    }


    /**
     * Da de alta un puesto con las competencias que requiere y su puntaje mínimo.
     * @param codigo          código del puesto, único en todo el sistema
     * @param nombre          nombre, único entre los puestos activos de la empresa
     * @param descripcion     descripción, opcional
     * @param empresa         empresa a la que pertenece
     * @param caracteristicas competencias requeridas y su puntaje mínimo
     * @param idUsuario       consultor que hace el alta, para la auditoría
     * @return el puesto creado
     * @throws ValidacionNegocioException   si no tiene competencias, alguna está repetida o dada de baja, o un
     *                                      puntaje mínimo está fuera de 0 a 10
     * @throws RecursoNoEncontradoException si una competencia no existe
     * @throws DatoDuplicadoException       si ya existe el código, o el nombre en la misma empresa
     */
    @Transactional
    public PuestoDTO altaPuesto(int codigo, String nombre, String descripcion, String empresa,
                                List<PuestoCompetenciaDTO> caracteristicas, int idUsuario) {
        validarCaracteristicas(caracteristicas);
        if (puestoDAO.buscarPorCodigo(codigo).isPresent()) {
            throw new DatoDuplicadoException("Ya existe un puesto con ese código.");
        }
        if (puestoDAO.existeNombreActivoEnEmpresa(nombre, empresa, codigo)) {
            throw new DatoDuplicadoException("Ya existe un puesto activo con ese nombre en la empresa.");
        }
        Puesto nuevo = new Puesto(codigo, nombre, empresa, descripcion);
        for (PuestoCompetenciaDTO c : caracteristicas) {
            nuevo.agregarCompetencia(competenciaActiva(c.getCodigoCompetencia()), c.getPuntajeMinimo());
        }
        puestoDAO.guardar(nuevo); // guarda también sus competencias requeridas (cascada)
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Puesto", nuevo.getIdPuesto());
        return aDTO(nuevo);
    }


    /**
     * Modifica los datos de un puesto y sus competencias requeridas.
     * Si el puesto ya tiene cuestionarios, no se pueden agregar ni quitar competencias, pero sí cambiar sus
     * puntajes mínimos.
     * @param codigo          código del puesto a modificar (no cambia)
     * @param nombre          nuevo nombre
     * @param descripcion     nueva descripción
     * @param empresa         nueva empresa
     * @param caracteristicas competencias requeridas y su puntaje mínimo
     * @param idUsuario       consultor que modifica, para la auditoría
     * @return el puesto modificado
     * @throws ValidacionNegocioException   igual que en el alta
     * @throws RecursoNoEncontradoException si el puesto no existe o está dado de baja
     * @throws DatoDuplicadoException       si el nombre ya existe en la misma empresa
     * @throws EntidadEnUsoException        si cambian las competencias y el puesto ya tiene cuestionarios
     */
    @Transactional
    public PuestoDTO modificarPuesto(int codigo, String nombre, String descripcion, String empresa,
                                     List<PuestoCompetenciaDTO> caracteristicas, int idUsuario) {
        validarCaracteristicas(caracteristicas);
        Puesto puesto = puestoActivo(codigo);
        if (puestoDAO.existeNombreActivoEnEmpresa(nombre, empresa, codigo)) {
            throw new DatoDuplicadoException("Ya existe un puesto activo con ese nombre en la empresa.");
        }

        Set<Integer> codigosActuales = new HashSet<>();
        puesto.getCompetenciasRequeridas().forEach(pc -> codigosActuales.add(pc.getCompetencia().getCodigo()));
        Set<Integer> codigosPedidos = new HashSet<>();
        caracteristicas.forEach(c -> codigosPedidos.add(c.getCodigoCompetencia()));
        if (!codigosActuales.equals(codigosPedidos) && puestoDAO.contarCuestionarios(codigo) > 0) {
            throw new EntidadEnUsoException("Ya existen cuestionarios generados para el puesto " + puesto.getNombre()
                    + ": no se pueden agregar ni quitar competencias. Sí puede modificar sus puntajes mínimos.");
        }

        puesto.setNombre(nombre);
        puesto.setNombreEmpresa(empresa);
        puesto.setDescripcion(descripcion);


        Map<Integer, PuestoCompetencia> actuales = new HashMap<>();
        puesto.getCompetenciasRequeridas().forEach(pc -> actuales.put(pc.getCompetencia().getCodigo(), pc));
        Set<Integer> pedidas = new HashSet<>();
        caracteristicas.forEach(c -> pedidas.add(c.getCodigoCompetencia()));

        puesto.getCompetenciasRequeridas().removeIf(pc -> !pedidas.contains(pc.getCompetencia().getCodigo()));
        for (PuestoCompetenciaDTO c : caracteristicas) {
            PuestoCompetencia existente = actuales.get(c.getCodigoCompetencia());
            if (existente != null) {
                existente.setPuntajeMinimo(c.getPuntajeMinimo());
            } else {
                puesto.agregarCompetencia(competenciaActiva(c.getCodigoCompetencia()), c.getPuntajeMinimo());
            }
        }

        puestoDAO.modificar(puesto);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Puesto", puesto.getIdPuesto());
        return aDTO(puesto);
    }


    /**
     * Baja lógica de un puesto. No se permite si tiene evaluaciones asociadas.
     * @param codigo    código del puesto
     * @param idUsuario consultor que da la baja, para la auditoría
     * @throws RecursoNoEncontradoException si no existe o ya estaba dado de baja
     * @throws EntidadEnUsoException        si tiene evaluaciones
     */
    @Transactional
    public void bajaPuesto(int codigo, int idUsuario) {
        Puesto puesto = puestoActivo(codigo);
        if (puestoDAO.contarEvaluaciones(codigo) > 0) {
            throw new EntidadEnUsoException("El puesto " + puesto.getNombre()
                    + " está siendo usado en la base de datos y no puede eliminarse");
        }
        puesto.setEstaActivo(false);
        puestoDAO.modificar(puesto);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Puesto", puesto.getIdPuesto());
    }


    private Puesto puestoActivo(int codigo) {
        Puesto puesto = buscarPuestoPorCodigo(codigo);
        if (!puesto.isEstaActivo()) {
            throw new RecursoNoEncontradoException("El puesto " + codigo + " está dado de baja");
        }
        return puesto;
    }

    private void validarCaracteristicas(List<PuestoCompetenciaDTO> caracteristicas) {
        if (caracteristicas == null || caracteristicas.isEmpty()) {
            throw new ValidacionNegocioException("El puesto necesita al menos una competencia requerida");
        }
        Set<Integer> vistas = new HashSet<>();
        for (PuestoCompetenciaDTO c : caracteristicas) {
            if (!vistas.add(c.getCodigoCompetencia())) {
                throw new ValidacionNegocioException("La competencia " + c.getCodigoCompetencia() + " está repetida");
            }
            Double minimo = c.getPuntajeMinimo();
            if (minimo == null || minimo < 0 || minimo > PUNTAJE_MAXIMO) {
                throw new ValidacionNegocioException("El puntaje mínimo debe estar entre 0 y " + (int) PUNTAJE_MAXIMO);
            }
        }
    }

    private Competencia competenciaActiva(int codigoCompetencia) {
        Competencia competencia = gestorDeCompetencias.obtenerCompetencia(codigoCompetencia);
        if (!competencia.isEstaActivo()) {
            throw new ValidacionNegocioException("La competencia " + codigoCompetencia + " está dada de baja");
        }
        return competencia;
    }

    private String vacioSiNulo(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private PuestoDTO aDTO(Puesto p) {
        List<PuestoCompetenciaDTO> competencias = p.getCompetenciasRequeridas().stream()
                .sorted(Comparator.comparing((PuestoCompetencia pc) -> pc.getCompetencia().getNombre()))
                .map(pc -> new PuestoCompetenciaDTO(pc.getCompetencia().getCodigo(),
                        pc.getCompetencia().getNombre(), pc.getPuntajeMinimo()))
                .toList();
        return new PuestoDTO(p.getCodigo(), p.getNombre(), p.getDescripcion(), p.getNombreEmpresa(), competencias);
    }
}
