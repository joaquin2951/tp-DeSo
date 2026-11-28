package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IPuestoDAO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.domain.PuestoCompetencia;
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

/** Gestión de puestos y sus competencias requeridas */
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
                .orElseThrow(() -> new IllegalArgumentException("No existe el puesto " + codigoPuesto));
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
    public List<String> obtenerEmpresas() {
        return puestoDAO.buscarEmpresasActivas();
    }

    @Transactional(readOnly = true)
    public List<CompetenciaDTO> obtenerCompetencias() {
        return gestorDeCompetencias.buscarCompetenciasActivas("");
    }


    @Transactional
    public ResultadoABM altaPuesto(int codigo, String nombre, String descripcion, String empresa,
                                   List<PuestoCompetenciaDTO> caracteristicas, int idUsuario) {
        validarCaracteristicas(caracteristicas);
        if (puestoDAO.buscarPorCodigo(codigo).isPresent()) {
            return ResultadoABM.CODIGO_DUPLICADO;
        }
        if (puestoDAO.existeNombreActivoEnEmpresa(nombre, empresa, codigo)) {
            return ResultadoABM.NOMBRE_DUPLICADO;
        }
        Puesto nuevo = new Puesto(codigo, nombre, empresa, descripcion);
        for (PuestoCompetenciaDTO c : caracteristicas) {
            nuevo.agregarCompetencia(competenciaActiva(c.getCodigoCompetencia()), c.getPuntajeMinimo());
        }
        puestoDAO.guardar(nuevo); // guarda también sus competencias requeridas (cascada)
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Puesto", nuevo.getIdPuesto());
        return ResultadoABM.OK;
    }


    @Transactional
    public ResultadoABM modificarPuesto(int codigo, String nombre, String descripcion, String empresa,
                                        List<PuestoCompetenciaDTO> caracteristicas, int idUsuario) {
        validarCaracteristicas(caracteristicas);
        Puesto puesto = buscarPuestoPorCodigo(codigo);
        if (!puesto.isEstaActivo()) {
            throw new IllegalArgumentException("El puesto " + codigo + " está dado de baja");
        }
        if (puestoDAO.existeNombreActivoEnEmpresa(nombre, empresa, codigo)) {
            return ResultadoABM.NOMBRE_DUPLICADO;
        }

        Set<Integer> codigosActuales = new HashSet<>();
        puesto.getCompetenciasRequeridas().forEach(pc -> codigosActuales.add(pc.getCompetencia().getCodigo()));
        Set<Integer> codigosPedidos = new HashSet<>();
        caracteristicas.forEach(c -> codigosPedidos.add(c.getCodigoCompetencia()));
        if (!codigosActuales.equals(codigosPedidos) && puestoDAO.contarCuestionarios(codigo) > 0) {
            return ResultadoABM.EN_USO;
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
        return ResultadoABM.OK;
    }

    /**
     * La baja lógica mo se permite si el puesto tiene evaluaciones asociadas
     */
    @Transactional
    public ResultadoABM bajaPuesto(int codigo, int idUsuario) {
        Puesto puesto = buscarPuestoPorCodigo(codigo);
        if (puestoDAO.contarEvaluaciones(codigo) > 0) {
            return ResultadoABM.EN_USO; // CU011 2.A: tiene evaluaciones asociadas
        }
        puesto.setEstaActivo(false);
        puestoDAO.modificar(puesto);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Puesto", puesto.getIdPuesto());
        return ResultadoABM.OK;
    }

    private void validarCaracteristicas(List<PuestoCompetenciaDTO> caracteristicas) {
        if (caracteristicas == null || caracteristicas.isEmpty()) {
            throw new IllegalArgumentException("El puesto necesita al menos una competencia requerida");
        }
        Set<Integer> vistas = new HashSet<>();
        for (PuestoCompetenciaDTO c : caracteristicas) {
            if (!vistas.add(c.getCodigoCompetencia())) {
                throw new IllegalArgumentException("La competencia " + c.getCodigoCompetencia() + " está repetida");
            }
            Double minimo = c.getPuntajeMinimo();
            if (minimo == null || minimo < 0 || minimo > PUNTAJE_MAXIMO) {
                throw new IllegalArgumentException("El puntaje mínimo debe estar entre 0 y " + (int) PUNTAJE_MAXIMO);
            }
        }
    }

    private Competencia competenciaActiva(int codigoCompetencia) {
        Competencia competencia = gestorDeCompetencias.obtenerCompetencia(codigoCompetencia);
        if (!competencia.isEstaActivo()) {
            throw new IllegalArgumentException("La competencia " + codigoCompetencia + " está dada de baja");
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
