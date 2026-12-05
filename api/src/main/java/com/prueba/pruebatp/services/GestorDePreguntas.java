package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IPreguntaDAO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.FactorDTO;
import com.prueba.pruebatp.DTO.ItemOpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDTO;
import com.prueba.pruebatp.DTO.OpcionDeRespuestaDTO;
import com.prueba.pruebatp.DTO.PreguntaDTO;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.ItemOpcion;
import com.prueba.pruebatp.domain.Opcion;
import com.prueba.pruebatp.domain.OpcionDeRespuesta;
import com.prueba.pruebatp.domain.Pregunta;
import com.prueba.pruebatp.exception.DatoDuplicadoException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class GestorDePreguntas {

    private static final double SUMA_PONDERACIONES = 10.0;
    private static final double TOLERANCIA = 1e-6;

    private final IPreguntaDAO preguntaDAO;
    private final GestorDeCompetencias gestorDeCompetencias;
    private final GestorDeFactores gestorDeFactores;
    private final GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;
    private final GestorDeAuditoria gestorDeAuditoria;

    @Autowired
    public GestorDePreguntas(IPreguntaDAO preguntaDAO,
                             GestorDeCompetencias gestorDeCompetencias,
                             GestorDeFactores gestorDeFactores,
                             GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas,
                             GestorDeAuditoria gestorDeAuditoria) {
        this.preguntaDAO = preguntaDAO;
        this.gestorDeCompetencias = gestorDeCompetencias;
        this.gestorDeFactores = gestorDeFactores;
        this.gestorOpcionesDeRespuestas = gestorOpcionesDeRespuestas;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }


    @Transactional(readOnly = true)
    public List<CompetenciaDTO> obtenerCompetencias() {
        return gestorDeCompetencias.buscarCompetencias("").stream()
                .filter(Competencia::isEstaActivo)
                .map(c -> new CompetenciaDTO(c.getCodigo(), c.getNombre(), c.getDescripcion()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> obtenerFactoresPorCompetencia(int codigoCompetencia) {
        return gestorDeFactores.buscarFactoresPorCompetencia(codigoCompetencia).stream()
                .filter(Factor::isEstaActivo)
                .map(f -> new FactorDTO(f.getCodigo(), f.getNombre(), f.getDescripcion(),
                        f.getCompetencia().getNombre(), f.getCompetencia().getCodigo(), f.getNroOrden()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OpcionDeRespuestaDTO> obtenerOpcionesDeRespuesta() {
        return gestorOpcionesDeRespuestas.buscarOpciones("").stream()
                .filter(OpcionDeRespuesta::isEstaActiva)
                .map(o -> new OpcionDeRespuestaDTO(o.getIdOpcionDeRespuesta(), o.getNombre(), o.getDescripcion(),
                        o.getItems().stream()
                                .map(i -> new ItemOpcionDTO(i.getIdItemOpcion(), i.getOrdenVisualizacion(), i.getDescripcion()))
                                .toList()))
                .toList();
    }

    /** codigoCompetencia y codigoFactor en null no filtran; nombre "" no filtra. */
    @Transactional(readOnly = true)
    public List<PreguntaDTO> buscarPreguntas(Integer codigoCompetencia, Integer codigoFactor, String nombre) {
        boolean sinNombre = nombre == null || nombre.isBlank();
        if(codigoCompetencia == null && codigoFactor == null && sinNombre){
            throw new ValidacionNegocioException("Búsqueda sin ningún criterio");
        }

        String filtroNombre = sinNombre ? "" : nombre.trim();
        return preguntaDAO.buscarPorFiltros(codigoCompetencia, codigoFactor, filtroNombre).stream()
                .map(this::aDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Pregunta> buscarPreguntasPorFactor(int codigoFactor) {
        return preguntaDAO.buscarPorFactor(codigoFactor);
    }


    @Transactional
    public void altaPregunta(String nombre, String pregunta, String descripcion,
                                              int codigoFactor, int idOpcionDeRespuesta,
                                              List<OpcionDTO> opciones, int idUsuario) {
        if (!validarPonderaciones(opciones)) {
            throw new ValidacionNegocioException("Las opciones no coinciden con las de la pregunta");
        }

        Factor factor = gestorDeFactores.obtenerFactor(codigoFactor);

        if (preguntaDAO.existePorNombreEnFactor(nombre, codigoFactor)
                || preguntaDAO.existePorPreguntaEnFactor(pregunta, codigoFactor)) {
            throw new DatoDuplicadoException("La pregunta esta duplicada");
        }

        OpcionDeRespuesta opcionDeRespuesta = gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(idOpcionDeRespuesta);

        Pregunta nueva = new Pregunta(nombre, pregunta, descripcion, factor);
        for (OpcionDTO dto : opciones) {
            ItemOpcion item = opcionDeRespuesta.getItems().stream()
                    .filter(i -> i.getIdItemOpcion() == dto.getIdItemOpcion())
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El ítem " + dto.getIdItemOpcion() + " no pertenece a la opción de respuesta seleccionada"));
            new Opcion(nueva, item, dto.getPonderacion()); // se agrega a la pregunta
        }

        preguntaDAO.guardar(nueva); // persiste la pregunta y sus opciones (composición)
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Pregunta", nueva.getIdPregunta());

    }


    /**
     * La competencia y el factor de una pregunta no se modifican. Si se mantiene la misma opción de respuesta, se
     * actualizan las ponderaciones en el lugar. Si se elige otra, las opciones anteriores se dan de baja (quedan para
     * las respuestas de cuestionarios ya contestados) y se crean las nuevas.
     */
    @Transactional
    public void modificarPregunta(int idPregunta, String nombre, String pregunta, String descripcion,
                                                   int idOpcionDeRespuesta, List<OpcionDTO> opciones,
                                                   int idUsuario) {
        if (!validarPonderaciones(opciones)) {
            throw new ValidacionNegocioException("Las opciones no coinciden con las de la pregunta");
        }

        Pregunta entidad = preguntaDAO.findById(idPregunta)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la pregunta " + idPregunta));
        if (!entidad.isEstaActiva()) {
            throw new RecursoNoEncontradoException("La pregunta " + idPregunta + " está dada de baja");
        }

        int codigoFactor = entidad.getFactor().getCodigo();
        if (preguntaDAO.existeOtraPorNombreEnFactor(nombre, codigoFactor, idPregunta)
                || preguntaDAO.existeOtraPorPreguntaEnFactor(pregunta, codigoFactor, idPregunta)) {
            throw new DatoDuplicadoException("La pregunta esta duplicada");
        }

        OpcionDeRespuesta conjunto = gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(idOpcionDeRespuesta);

        entidad.setNombre(nombre);
        entidad.setPregunta(pregunta);
        entidad.setDescripcion(descripcion);

        List<Opcion> vigentes = entidad.getOpciones().stream().filter(Opcion::isEstaActiva).toList();
        boolean mismoConjunto = !vigentes.isEmpty() && vigentes.get(0).getItemOpcion()
                .getOpcionDeRespuesta().getIdOpcionDeRespuesta() == idOpcionDeRespuesta;

        if (mismoConjunto) {
            if (opciones.size() != vigentes.size()) {
                throw new IllegalArgumentException("Las opciones no coinciden con las de la pregunta");
            }
            for (Opcion existente : vigentes) {
                OpcionDTO dto = opciones.stream()
                        .filter(d -> d.getIdItemOpcion() == existente.getItemOpcion().getIdItemOpcion())
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Falta la ponderación del ítem " + existente.getItemOpcion().getIdItemOpcion()));
                existente.setPonderacion(dto.getPonderacion());
            }
        } else {
            vigentes.forEach(o -> o.setEstaActiva(false));
            for (OpcionDTO dto : opciones) {
                ItemOpcion item = conjunto.getItems().stream()
                        .filter(i -> i.getIdItemOpcion() == dto.getIdItemOpcion())
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException(
                                "El ítem " + dto.getIdItemOpcion() + " no pertenece a la opción de respuesta seleccionada"));
                new Opcion(entidad, item, dto.getPonderacion()); // se agrega a la pregunta
            }
        }

        preguntaDAO.modificar(entidad);
        gestorDeAuditoria.registrar(idUsuario, "MODIFICACION", "Pregunta", idPregunta);

    }


    /** Baja lógica: la pregunta deja de estar activa pero se conserva para los cuestionarios ya armados */
    @Transactional
    public void bajaPregunta(int idPregunta, int idUsuario) {
        Pregunta pregunta = preguntaDAO.findById(idPregunta)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la pregunta " + idPregunta));
        pregunta.setEstaActiva(false);
        preguntaDAO.modificar(pregunta);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Pregunta", idPregunta);
    }

    // Mínimo 2 opciones, cada ponderación >= 0 (null = inválida) y suma exactamente 10
    private boolean validarPonderaciones(List<OpcionDTO> opciones) {
        if (opciones == null || opciones.size() < 2) return false;
        double suma = 0;
        for (OpcionDTO o : opciones) {
            if (o.getPonderacion() == null || o.getPonderacion() < 0) return false;
            suma += o.getPonderacion();
        }
        return Math.abs(suma - SUMA_PONDERACIONES) < TOLERANCIA;
    }

    private PreguntaDTO aDTO(Pregunta p) {
        Factor factor = p.getFactor();
        Competencia competencia = factor.getCompetencia();

        PreguntaDTO dto = new PreguntaDTO();
        dto.setIdPregunta(p.getIdPregunta());
        dto.setNombre(p.getNombre());
        dto.setPregunta(p.getPregunta());
        dto.setDescripcion(p.getDescripcion());
        dto.setCodigoCompetencia(competencia.getCodigo());
        dto.setNombreCompetencia(competencia.getNombre());
        dto.setCodigoFactor(factor.getCodigo());
        dto.setNombreFactor(factor.getNombre());

        List<Opcion> opciones = p.getOpciones().stream().filter(Opcion::isEstaActiva).toList();
        if (!opciones.isEmpty()) {
            OpcionDeRespuesta conjunto = opciones.get(0).getItemOpcion().getOpcionDeRespuesta();
            dto.setIdOpcionDeRespuesta(conjunto.getIdOpcionDeRespuesta());
            dto.setNombreOpcionDeRespuesta(conjunto.getNombre());
        }
        dto.setOpciones(opciones.stream()
                .map(o -> new OpcionDTO(o.getItemOpcion().getIdItemOpcion(),
                        o.getItemOpcion().getOrdenVisualizacion(),
                        o.getItemOpcion().getDescripcion(),
                        o.getPonderacion()))
                .sorted(Comparator.comparingInt(OpcionDTO::getOrdenVisualizacion))
                .toList());
        return dto;
    }
}
