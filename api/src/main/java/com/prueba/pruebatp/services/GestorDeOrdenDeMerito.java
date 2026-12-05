package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IEvaluacionDAO;
import com.prueba.pruebatp.DAO.IRespuestaCandidatoDAO;
import com.prueba.pruebatp.DAO.IResultadoCompetenciaDAO;
import com.prueba.pruebatp.DTO.ArchivoGenerado;
import com.prueba.pruebatp.DTO.EvaluacionDTO;
import com.prueba.pruebatp.DTO.LineaOrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.OrdenDeMeritoDTO;
import com.prueba.pruebatp.DTO.PuestoOrdenMeritoDTO;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Evaluacion;
import com.prueba.pruebatp.domain.Opcion;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.domain.PuestoCompetencia;
import com.prueba.pruebatp.domain.Reportable;
import com.prueba.pruebatp.domain.ReporteOrdenDeMerito;
import com.prueba.pruebatp.domain.RespuestaCandidato;
import com.prueba.pruebatp.domain.ResultadoCompetencia;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Emitir Orden de Merito
 */
@Service
public class GestorDeOrdenDeMerito {

    private final GestorDePuestos gestorDePuestos;
    private final IEvaluacionDAO evaluacionDAO;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IResultadoCompetenciaDAO resultadoCompetenciaDAO;
    private final IRespuestaCandidatoDAO respuestaDAO;

    @Autowired
    public GestorDeOrdenDeMerito(GestorDePuestos gestorDePuestos,
                                 IEvaluacionDAO evaluacionDAO,
                                 ICuestionarioDAO cuestionarioDAO,
                                 IResultadoCompetenciaDAO resultadoCompetenciaDAO,
                                 IRespuestaCandidatoDAO respuestaDAO) {
        this.gestorDePuestos = gestorDePuestos;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.resultadoCompetenciaDAO = resultadoCompetenciaDAO;
        this.respuestaDAO = respuestaDAO;
    }

    //búsqueda de puestos

    /** Los filtros vacíos ("") no filtran. Incluye los puestos sin evaluaciones. */
    @Transactional(readOnly = true)
    public List<PuestoOrdenMeritoDTO> buscarPuestosParaOrdenMerito(String codigo, String nombre, String empresa) {
        List<PuestoOrdenMeritoDTO> resultado = new ArrayList<>();
        for (Puesto puesto : gestorDePuestos.buscarPuestos(codigo, nombre, empresa)) {
            List<String> candidatos = new ArrayList<>();
            List<String> completas = new ArrayList<>();

            for (Evaluacion evaluacion : evaluacionDAO.buscarPorPuesto(puesto.getCodigo())) {
                boolean tieneCompletos = false;
                for (Cuestionario c : cuestionarioDAO.buscarPorEvaluacion(evaluacion.getIdEvaluacion())) {
                    String nombreCandidato = c.getCandidato().getUsuario().getApellido() + ", "
                            + c.getCandidato().getUsuario().getNombre();
                    if (!candidatos.contains(nombreCandidato)) {
                        candidatos.add(nombreCandidato);
                    }
                    if (c.getEstado() == EstadoCuestionario.COMPLETO) {
                        tieneCompletos = true;
                    }
                }
                if (tieneCompletos) {
                    completas.add("Evaluación " + evaluacion.getNroEvaluacion());
                }
            }
            resultado.add(new PuestoOrdenMeritoDTO(puesto.getCodigo(), puesto.getNombre(),
                    puesto.getNombreEmpresa(), candidatos, completas));
        }
        return resultado;
    }

    // evaluaciones del puesto

    /**
     * Evaluaciones del puesto, con la cantidad de cuestionarios de cada una. Arroja
     * @throws RecursoNoEncontradoException si no existe el puesto
     */
    @Transactional(readOnly = true)
    public List<EvaluacionDTO> seleccionarEvaluaciones(int codigoPuesto) {
        gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto); // 404 si no existe, en lugar de una lista vacía
        List<EvaluacionDTO> evaluaciones = new ArrayList<>();
        for (Evaluacion e : evaluacionDAO.buscarPorPuesto(codigoPuesto)) {
            int cantidad = cuestionarioDAO.buscarPorEvaluacion(e.getIdEvaluacion()).size();
            evaluaciones.add(new EvaluacionDTO(e.getIdEvaluacion(), e.getNroEvaluacion(),
                    e.getPuesto().getNombre(), e.getFechaCreacion(), cantidad));
        }
        return evaluaciones;
    }

    //  generación del orden de mérito

    /**
     * Un cuestionario COMPLETO es Aprobado si el puntaje de cada competencia del puesto alcanza el puntaje mínimo
     * pedido; si no, No Aprobado. Tiran:
     * @param codigoPuesto  puesto del orden de mérito
     * @param idsEvaluacion evaluaciones elegidas; tienen que ser del puesto (los repetidos se cuentan una vez)
     * @throws RecursoNoEncontradoException si no existe el puesto o alguna evaluación
     * @throws ValidacionNegocioException   si no se eligió ninguna evaluación o alguna es de otro puesto
     */
    @Transactional(readOnly = true)
    public OrdenDeMeritoDTO generarOrdenDeMerito(int codigoPuesto, List<Integer> idsEvaluacion) {
        Puesto puesto = gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto);
        List<Evaluacion> evaluaciones = evaluacionesDelPuesto(puesto, idsEvaluacion);

        List<LineaOrdenDeMeritoDTO> aprobados = new ArrayList<>();
        List<LineaOrdenDeMeritoDTO> noAprobados = new ArrayList<>();
        List<LineaOrdenDeMeritoDTO> resto = new ArrayList<>();
        List<String> nombresEvaluaciones = new ArrayList<>();
        int postulantes = 0;

        for (Evaluacion evaluacion : evaluaciones) {
            nombresEvaluaciones.add("Evaluación " + evaluacion.getNroEvaluacion() + " - "
                    + evaluacion.getFechaCreacion().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));

            for (Cuestionario c : cuestionarioDAO.buscarPorEvaluacion(evaluacion.getIdEvaluacion())) {
                postulantes++;
                if (c.getEstado() == EstadoCuestionario.COMPLETO) {
                    boolean[] cumple = new boolean[1];
                    double puntajeFinal = calcularPuntajeFinal(c, puesto, cumple);
                    LineaOrdenDeMeritoDTO linea = aLinea(c, puntajeFinal, cumple[0] ? "APROBADO" : "NO_APROBADO");
                    (cumple[0] ? aprobados : noAprobados).add(linea);
                } else {
                    resto.add(aLinea(c, null, c.getEstado().name()));
                }
            }
        }

        Comparator<LineaOrdenDeMeritoDTO> porPuntaje = Comparator
                .comparing(LineaOrdenDeMeritoDTO::getPuntajeFinal, Comparator.reverseOrder())
                .thenComparing(LineaOrdenDeMeritoDTO::getApellidoCandidato);
        aprobados.sort(porPuntaje);
        noAprobados.sort(porPuntaje);
        asignarPosiciones(aprobados);
        asignarPosiciones(noAprobados);
        // A (activo), E (en proceso), I (incompleto), S (sin contestar)
        resto.sort(Comparator.comparing(LineaOrdenDeMeritoDTO::getEstadoFinal)
                .thenComparing(LineaOrdenDeMeritoDTO::getApellidoCandidato));

        List<LineaOrdenDeMeritoDTO> lineas = new ArrayList<>(aprobados);
        lineas.addAll(noAprobados);
        lineas.addAll(resto);

        return new OrdenDeMeritoDTO(puesto.getCodigo(), puesto.getNombre(), puesto.getNombreEmpresa(),
                LocalDate.now(), postulantes, nombresEvaluaciones, lineas);
    }

    // impresión

    /**
     * El orden de mérito como página HTML imprimible, para descargar.
     * El gestor trabaja con la interfaz {@link Reportable}; la página la arma {@link ReporteOrdenDeMerito} con el
     * método plantilla de {@link com.prueba.pruebatp.domain.ReporteHtml}. Tira:
     * @throws RecursoNoEncontradoException si no existe el puesto o alguna evaluación
     * @throws ValidacionNegocioException   si no se eligió ninguna evaluación o alguna es de otro puesto
     */
    @Transactional(readOnly = true)
    public ArchivoGenerado emitirOrdenDeMerito(int codigoPuesto, List<Integer> idsEvaluacion) {
        Reportable reporte = new ReporteOrdenDeMerito(generarOrdenDeMerito(codigoPuesto, idsEvaluacion));
        return reporte.emitirReporte();
    }

    /** Busca las evaluaciones elegidas y controla que sean del puesto. */
    private List<Evaluacion> evaluacionesDelPuesto(Puesto puesto, List<Integer> idsEvaluacion) {
        if (idsEvaluacion == null || idsEvaluacion.isEmpty()) {
            throw new ValidacionNegocioException("Seleccione al menos una evaluación");
        }
        List<Evaluacion> evaluaciones = new ArrayList<>();
        for (int id : new LinkedHashSet<>(idsEvaluacion)) {
            Evaluacion evaluacion = evaluacionDAO.findById(id)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la evaluación " + id));
            if (evaluacion.getPuesto().getCodigo() != puesto.getCodigo()) {
                throw new ValidacionNegocioException("La evaluación " + evaluacion.getNroEvaluacion()
                        + " no corresponde al puesto " + puesto.getNombre());
            }
            evaluaciones.add(evaluacion);
        }
        return evaluaciones;
    }

    private void asignarPosiciones(List<LineaOrdenDeMeritoDTO> lineas) {
        for (int i = 0; i < lineas.size(); i++) {
            lineas.get(i).setPosicionRanking(i + 1);
        }
    }

    /** Devuelve el puntaje final (0 a 100) y deja en cumpleTodas[0] si alcanza el mínimo en todas las competencias. */
    private double calcularPuntajeFinal(Cuestionario cuestionario, Puesto puesto, boolean[] cumpleTodas) {
        Map<Integer, Double> obtenido = new HashMap<>();
        for (ResultadoCompetencia r : resultadoCompetenciaDAO.buscarPorCuestionario(cuestionario.getIdCuestionario())) {
            obtenido.put(r.getCompetencia().getCodigo(), r.getPuntajeObtenido());
        }
        Map<Integer, Double> maximo = maximoPosiblePorCompetencia(cuestionario.getIdCuestionario());

        boolean cumple = true;
        double sumaPorcentajes = 0;
        for (PuestoCompetencia pc : puesto.getCompetenciasRequeridas()) {
            int codigo = pc.getCompetencia().getCodigo();
            double puntaje = obtenido.getOrDefault(codigo, 0.0);
            if (puntaje < pc.getPuntajeMinimo()) {
                cumple = false;
            }
            double max = maximo.getOrDefault(codigo, 0.0);
            sumaPorcentajes += max > 0 ? puntaje / max : 0;
        }
        cumpleTodas[0] = cumple;

        int cantidad = puesto.getCompetenciasRequeridas().size();
        double final100 = cantidad == 0 ? 0 : sumaPorcentajes / cantidad * 100;
        return Math.round(final100 * 100.0) / 100.0;
    }

    // Máximo de cada competencia: promedio, entre las preguntas contestadas, de la mayor ponderación de sus opciones
    private Map<Integer, Double> maximoPosiblePorCompetencia(int idCuestionario) {
        Map<Integer, Double> suma = new HashMap<>();
        Map<Integer, Integer> cantidad = new HashMap<>();
        for (RespuestaCandidato r : respuestaDAO.buscarPorCuestionario(idCuestionario)) {
            int codigo = r.getBloquePregunta().getPregunta().getFactor().getCompetencia().getCodigo();
            double mayor = r.getBloquePregunta().getPregunta().getOpciones().stream()
                    .filter(Opcion::isEstaActiva)
                    .mapToDouble(Opcion::getPonderacion)
                    .max().orElse(0);
            suma.merge(codigo, mayor, Double::sum);
            cantidad.merge(codigo, 1, Integer::sum);
        }
        Map<Integer, Double> maximo = new HashMap<>();
        suma.forEach((codigo, total) -> maximo.put(codigo, total / cantidad.get(codigo)));
        return maximo;
    }

    private LineaOrdenDeMeritoDTO aLinea(Cuestionario c, Double puntajeFinal, String estadoFinal) {
        var usuario = c.getCandidato().getUsuario();
        return new LineaOrdenDeMeritoDTO(0, usuario.getTipoDocumento(), usuario.getNroDocumento(),
                usuario.getNombre(), usuario.getApellido(), puntajeFinal, estadoFinal,
                c.getFechaHoraInicio() == null ? null : c.getFechaHoraInicio().toLocalDate(),
                c.getFechaFinalizacion(),
                c.getFechaHoraUltimoIngreso() == null ? null : c.getFechaHoraUltimoIngreso().toLocalDate(),
                c.getCantidadAccesos());
    }
}
