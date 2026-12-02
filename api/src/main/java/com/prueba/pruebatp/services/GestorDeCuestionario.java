package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IBloqueCuestionarioDAO;
import com.prueba.pruebatp.DAO.IConfiguracionDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IRespuestaCandidatoDAO;
import com.prueba.pruebatp.DAO.IResultadoCompetenciaDAO;
import com.prueba.pruebatp.DAO.IResultadoFactorDAO;
import com.prueba.pruebatp.DTO.BloqueCuestionarioDTO;
import com.prueba.pruebatp.DTO.CuestionarioDTO;
import com.prueba.pruebatp.DTO.OpcionCuestionarioDTO;
import com.prueba.pruebatp.DTO.PreguntaCuestionarioDTO;
import com.prueba.pruebatp.DTO.RespuestaCandidatoDTO;
import com.prueba.pruebatp.DTO.ResultadoGuardadoBloqueDTO;
import com.prueba.pruebatp.domain.BloqueCuestionario;
import com.prueba.pruebatp.domain.BloquePregunta;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.ConfiguracionSistema;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.Opcion;
import com.prueba.pruebatp.domain.Pregunta;
import com.prueba.pruebatp.domain.PuestoCompetencia;
import com.prueba.pruebatp.domain.RespuestaCandidato;
import com.prueba.pruebatp.domain.ResultadoCompetencia;
import com.prueba.pruebatp.domain.ResultadoFactor;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.CuestionarioNoDisponibleException;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Completar cuestionario: ingreso del candidato, armado de los bloques, guardado de respuestas,
 * finalización y cálculo de puntajes.
 */
@Service
public class GestorDeCuestionario {

    private static final int PREGUNTAS_POR_FACTOR = 2;

    private final SecureRandom azar = new SecureRandom();

    private final GestorDeFactores gestorDeFactores;
    private final GestorDePreguntas gestorDePreguntas;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final IBloqueCuestionarioDAO bloqueDAO;
    private final IRespuestaCandidatoDAO respuestaDAO;
    private final IResultadoFactorDAO resultadoFactorDAO;
    private final IResultadoCompetenciaDAO resultadoCompetenciaDAO;

    @Autowired
    public GestorDeCuestionario(GestorDeFactores gestorDeFactores,
                                GestorDePreguntas gestorDePreguntas,
                                ICuestionarioDAO cuestionarioDAO,
                                IConfiguracionDAO configuracionDAO,
                                IBloqueCuestionarioDAO bloqueDAO,
                                IRespuestaCandidatoDAO respuestaDAO,
                                IResultadoFactorDAO resultadoFactorDAO,
                                IResultadoCompetenciaDAO resultadoCompetenciaDAO) {
        this.gestorDeFactores = gestorDeFactores;
        this.gestorDePreguntas = gestorDePreguntas;
        this.cuestionarioDAO = cuestionarioDAO;
        this.configuracionDAO = configuracionDAO;
        this.bloqueDAO = bloqueDAO;
        this.respuestaDAO = respuestaDAO;
        this.resultadoFactorDAO = resultadoFactorDAO;
        this.resultadoCompetenciaDAO = resultadoCompetenciaDAO;
    }

    //Verificar el estado del cuestionario

    /**
     * Devuelve el cuestionario activo o en proceso del candidato. Si se venció el tiempo lo pasa a
     * INCOMPLETO / SIN_CONTESTAR; si sigue vigente registra el acceso. El límite de accesos ya se validó en el login.
     *
     * @param legajo legajo del candidato
     * @return el cuestionario, con su estado, tiempo restante e instrucciones
     * @throws CuestionarioNoDisponibleException si el candidato no tiene un cuestionario activo o en proceso
     */
    @Transactional
    public CuestionarioDTO obtenerCuestionarioActivo(int legajo) {
        Cuestionario cuestionario = cuestionarioDAO.buscarActivoPorCandidato(legajo)
                .orElseThrow(() -> new CuestionarioNoDisponibleException(
                        "El candidato no tiene un cuestionario activo"));
        ConfiguracionSistema configuracion = configuracionDAO.obtener();

        LocalDateTime fechaReferencia = null;
        if (verificarLimiteTiempo(cuestionario)) {
            fechaReferencia = cuestionario.getFechaHoraInicio();
            actualizarEstado(cuestionario, EstadoCuestionario.INCOMPLETO);
            cuestionarioDAO.modificar(cuestionario);
        } else if (verificarLimiteTiempoActivo(cuestionario, configuracion)) {
            fechaReferencia = fechaCreacion(cuestionario).plusHours(configuracion.getTiempoMaximoActivoHoras());
            actualizarEstado(cuestionario, EstadoCuestionario.SIN_CONTESTAR);
            cuestionarioDAO.modificar(cuestionario);
        } else {
            cuestionario.setCantidadAccesos(cuestionario.getCantidadAccesos() + 1);
            cuestionario.setFechaHoraUltimoIngreso(LocalDateTime.now());
            cuestionarioDAO.modificar(cuestionario);
        }

        return new CuestionarioDTO(cuestionario.getIdCuestionario(), cuestionario.getEstado(),
                cuestionario.getTiempoMaximoMinutos(), fechaReferencia,
                segundosRestantes(cuestionario), configuracion.getTextoInstrucciones());
    }

    //armado del cuestionario

    /**
     * Primer ingreso: arma los bloques y pasa a EN_PROCESO. Reingreso: solo recupera el progreso.
     *
     * @param idCuestionario cuestionario del candidato
     * @return el primer bloque sin responder, o {@code null} si ya estaban todos respondidos (en ese caso lo finaliza)
     * @throws RecursoNoEncontradoException      si el cuestionario no existe
     * @throws CuestionarioNoDisponibleException si ya terminó (completo, incompleto o sin contestar)
     */
    @Transactional
    public BloqueCuestionarioDTO iniciarCuestionario(int idCuestionario) {
        Cuestionario cuestionario = buscarCuestionario(idCuestionario);

        if (cuestionario.getEstado() == EstadoCuestionario.ACTIVO) {
            armarBloques(cuestionario);
            actualizarEstado(cuestionario, EstadoCuestionario.EN_PROCESO);
            cuestionario.setFechaHoraInicio(LocalDateTime.now());
            cuestionarioDAO.modificar(cuestionario);
        } else if (cuestionario.getEstado() != EstadoCuestionario.EN_PROCESO) {
            throw new CuestionarioNoDisponibleException("El cuestionario no está disponible para completarse");
        }

        BloqueCuestionario pendiente = obtenerPrimerBloquePendiente(cuestionario);
        if (pendiente == null) {
            //ya estaban todos los bloques respondidos pero no se llegó a cerrar el cuestionario
            finalizarCuestionario(idCuestionario);
            return null;
        }
        return aDTO(pendiente, cuestionario);
    }

    //guardar las respuestas de un bloque

    /**
     * Guarda las respuestas de un bloque. Si falta responder alguna pregunta no guarda nada y lo informa.
     *
     * @param idCuestionario cuestionario del candidato
     * @param nroBloque      número del bloque que se responde
     * @param respuestas     opción elegida para cada pregunta del bloque
     * @return si quedaron preguntas sin responder y, si no, el siguiente bloque ({@code null} si era el último)
     * @throws RecursoNoEncontradoException si no existe el cuestionario o el bloque
     * @throws ValidacionNegocioException   si una pregunta no es del bloque o una opción no es de la pregunta
     */
    @Transactional
    public ResultadoGuardadoBloqueDTO guardarRespuestasBloque(int idCuestionario, int nroBloque,
                                                              List<RespuestaCandidatoDTO> respuestas) {
        Cuestionario cuestionario = buscarCuestionario(idCuestionario);
        List<BloqueCuestionario> bloques = bloqueDAO.buscarPorCuestionario(idCuestionario);
        BloqueCuestionario bloque = bloques.stream()
                .filter(b -> b.getNumeroBloque() == nroBloque)
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el bloque " + nroBloque));

        Map<Integer, BloquePregunta> preguntasDelBloque = new HashMap<>();
        bloque.getPreguntas().forEach(bp -> preguntasDelBloque.put(bp.getIdBloquePregunta(), bp));

        List<BloquePregunta> conRespuestaNueva = new ArrayList<>();
        LocalDateTime ahora = LocalDateTime.now();
        for (RespuestaCandidatoDTO dto : respuestas) {
            BloquePregunta bp = preguntasDelBloque.get(dto.getIdBloquePregunta());
            if (bp == null) {
                throw new ValidacionNegocioException("La pregunta no pertenece al bloque");
            }
            if (bp.getRespuesta() != null) {
                continue; // ya respondida (reenvío del mismo bloque)
            }
            Opcion opcion = bp.getPregunta().getOpciones().stream()
                    .filter(o -> o.getIdOpcion() == dto.getIdOpcion())
                    .findFirst()
                    .orElseThrow(() -> new ValidacionNegocioException("La opción no pertenece a la pregunta"));
            new RespuestaCandidato(bp, opcion, ahora); // se enlaza con bp.setRespuesta(...)
            conRespuestaNueva.add(bp);
        }

        if (!bloque.validarBloqueRespondido()) {
            // No se guarda nada: se deshace el enlace en memoria para que no se persista una respuesta parcial
            conRespuestaNueva.forEach(bp -> bp.setRespuesta(null));
            return new ResultadoGuardadoBloqueDTO(true, null);
        }

        for (BloquePregunta bp : conRespuestaNueva) {
            respuestaDAO.guardar(bp.getRespuesta());
        }
        bloque.setEstaCompleto(true);
        bloqueDAO.modificar(bloque);

        BloqueCuestionario siguiente = obtenerPrimerBloquePendiente(cuestionario);
        return new ResultadoGuardadoBloqueDTO(false, siguiente == null ? null : aDTO(siguiente, cuestionario));
    }

    //finalización y cálculo de puntajes

    /**
     * Si todos los bloques están respondidos calcula los puntajes y queda COMPLETO; si no, queda INCOMPLETO.
     * Si el cuestionario ya estaba cerrado, no hace nada.
     *
     * @param idCuestionario cuestionario del candidato
     * @throws RecursoNoEncontradoException si el cuestionario no existe
     */
    @Transactional
    public void finalizarCuestionario(int idCuestionario) {
        Cuestionario cuestionario = buscarCuestionario(idCuestionario);
        if (cuestionario.getEstado() != EstadoCuestionario.EN_PROCESO
                && cuestionario.getEstado() != EstadoCuestionario.ACTIVO) {
            return; // ya estaba cerrado
        }

        boolean completo = obtenerPrimerBloquePendiente(cuestionario) == null
                && !bloqueDAO.buscarPorCuestionario(idCuestionario).isEmpty();
        if (completo) {
            calcularPuntajes(cuestionario);
            actualizarEstado(cuestionario, EstadoCuestionario.COMPLETO);
        } else {
            actualizarEstado(cuestionario, EstadoCuestionario.INCOMPLETO);
        }
        cuestionario.setFechaFinalizacion(LocalDate.now());
        cuestionario.setHoraFinalizacion(LocalTime.now());
        cuestionarioDAO.modificar(cuestionario);
    }


    private Cuestionario buscarCuestionario(int idCuestionario) {
        return cuestionarioDAO.buscarPorId(idCuestionario)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el cuestionario " + idCuestionario));
    }

    private void actualizarEstado(Cuestionario cuestionario, EstadoCuestionario nuevoEstado) {
        cuestionario.actualizarEstado(nuevoEstado);
    }

    // EN_PROCESO y se superó el tiempo máximo para completarlo
    private boolean verificarLimiteTiempo(Cuestionario cuestionario) {
        return cuestionario.getEstado() == EstadoCuestionario.EN_PROCESO
                && cuestionario.getFechaHoraInicio() != null
                && cuestionario.getFechaHoraInicio().plusMinutes(cuestionario.getTiempoMaximoMinutos())
                .isBefore(LocalDateTime.now());
    }

    // ACTIVO y se superó el tiempo máximo para iniciarlo
    private boolean verificarLimiteTiempoActivo(Cuestionario cuestionario, ConfiguracionSistema configuracion) {
        return cuestionario.getEstado() == EstadoCuestionario.ACTIVO
                && fechaCreacion(cuestionario).plusHours(configuracion.getTiempoMaximoActivoHoras())
                .isBefore(LocalDateTime.now());
    }

    private LocalDateTime fechaCreacion(Cuestionario cuestionario) {
        return LocalDateTime.of(cuestionario.getFechaCreacion(), cuestionario.getHoraCreacion());
    }

    private long segundosRestantes(Cuestionario cuestionario) {
        if (cuestionario.getFechaHoraInicio() == null) {
            return cuestionario.getTiempoMaximoMinutos() * 60L;
        }
        LocalDateTime fin = cuestionario.getFechaHoraInicio().plusMinutes(cuestionario.getTiempoMaximoMinutos());
        return Math.max(0, Duration.between(LocalDateTime.now(), fin).getSeconds());
    }

    // Las competencias se obtienen navegando Cuestionario > Evaluacion > Puesto > PuestoCompetencia
    private void armarBloques(Cuestionario cuestionario) {
        ConfiguracionSistema configuracion = configuracionDAO.obtener();

        List<Pregunta> seleccionadas = new ArrayList<>();
        for (PuestoCompetencia pc : cuestionario.getEvaluacion().getPuesto().getCompetenciasRequeridas()) {
            for (Factor factor : gestorDeFactores.buscarFactoresPorCompetencia(pc.getCompetencia().getCodigo())) {
                if (!factor.isEstaActivo()) {
                    continue;
                }
                List<Pregunta> delFactor = new ArrayList<>(gestorDePreguntas.buscarPreguntasPorFactor(factor.getCodigo()));
                if (delFactor.size() < PREGUNTAS_POR_FACTOR) {
                    continue; // solo se evalúan los factores que disponen de al menos 2 preguntas
                }
                Collections.shuffle(delFactor, azar);
                seleccionadas.addAll(delFactor.subList(0, PREGUNTAS_POR_FACTOR));
            }
        }
        if (seleccionadas.isEmpty()) {
            throw new IllegalStateException("No hay preguntas para armar el cuestionario");
        }

        Collections.shuffle(seleccionadas, azar);
        int porBloque = Math.max(1, configuracion.getPreguntasPorBloque());

        int numeroBloque = 0;
        for (int desde = 0; desde < seleccionadas.size(); desde += porBloque) {
            numeroBloque++;
            BloqueCuestionario bloque = new BloqueCuestionario(numeroBloque, cuestionario);
            List<Pregunta> delBloque = seleccionadas.subList(desde, Math.min(desde + porBloque, seleccionadas.size()));
            int orden = 1;
            for (Pregunta pregunta : delBloque) {
                new BloquePregunta(orden++, bloque, pregunta);
            }
            bloqueDAO.guardar(bloque); // persiste el bloque y sus BloquePregunta (composición)
        }
    }

    private BloqueCuestionario obtenerPrimerBloquePendiente(Cuestionario cuestionario) {
        return bloqueDAO.buscarPorCuestionario(cuestionario.getIdCuestionario()).stream()
                .filter(b -> !b.isEstaCompleto())
                .min(Comparator.comparingInt(BloqueCuestionario::getNumeroBloque))
                .orElse(null);
    }

    /**
     * Puntaje del factor = suma de las ponderaciones de las opciones elegidas / 2 (se evalúan 2 preguntas por factor).
     * Puntaje de la competencia = promedio de los puntajes de sus factores evaluados.
     */
    private void calcularPuntajes(Cuestionario cuestionario) {
        List<RespuestaCandidato> respuestas = respuestaDAO.buscarPorCuestionario(cuestionario.getIdCuestionario());

        Map<Integer, Double> sumaPorFactor = new HashMap<>();
        for (RespuestaCandidato r : respuestas) {
            int idFactor = r.getBloquePregunta().getPregunta().getFactor().getIdFactor();
            sumaPorFactor.merge(idFactor, r.getOpcion().getPonderacion(), Double::sum);
        }

        for (PuestoCompetencia pc : cuestionario.getEvaluacion().getPuesto().getCompetenciasRequeridas()) {
            Competencia competencia = pc.getCompetencia();
            double sumaPuntajes = 0;
            int factoresEvaluados = 0;

            for (Factor factor : gestorDeFactores.buscarFactoresPorCompetencia(competencia.getCodigo())) {
                Double suma = sumaPorFactor.get(factor.getIdFactor());
                if (suma == null) {
                    continue; // el factor no entró en este cuestionario
                }
                double puntajeFactor = suma / PREGUNTAS_POR_FACTOR;
                resultadoFactorDAO.guardar(new ResultadoFactor(cuestionario, factor, puntajeFactor));
                sumaPuntajes += puntajeFactor;
                factoresEvaluados++;
            }

            if (factoresEvaluados > 0) {
                resultadoCompetenciaDAO.guardar(
                        new ResultadoCompetencia(cuestionario, competencia, sumaPuntajes / factoresEvaluados));
            }
        }
    }

    private BloqueCuestionarioDTO aDTO(BloqueCuestionario bloque, Cuestionario cuestionario) {
        int total = bloqueDAO.buscarPorCuestionario(cuestionario.getIdCuestionario()).size();

        List<PreguntaCuestionarioDTO> preguntas = bloque.getPreguntas().stream()
                .map(bp -> new PreguntaCuestionarioDTO(bp.getIdBloquePregunta(), bp.getOrden(),
                        bp.getPregunta().getPregunta(), bp.getPregunta().getDescripcion(),
                        bp.getPregunta().getOpciones().stream()
                                .filter(Opcion::isEstaActiva)
                                .sorted(Comparator.comparingInt(o -> o.getItemOpcion().getOrdenVisualizacion()))
                                .map(o -> new OpcionCuestionarioDTO(o.getIdOpcion(), o.getItemOpcion().getDescripcion()))
                                .toList()))
                .toList();

        return new BloqueCuestionarioDTO(cuestionario.getIdCuestionario(), bloque.getNumeroBloque(), total,
                bloque.getNumeroBloque() == total, segundosRestantes(cuestionario), preguntas);
    }
}
