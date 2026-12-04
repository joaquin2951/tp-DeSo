package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IEvaluacionDAO;
import com.prueba.pruebatp.DAO.IResultadoCompetenciaDAO;
import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.DTO.ArchivoGenerado;
import com.prueba.pruebatp.DTO.CandidatoEvaluadoDTO;
import com.prueba.pruebatp.DTO.FilaComparativaDTO;
import com.prueba.pruebatp.DTO.FuncionEvaluadaDTO;
import com.prueba.pruebatp.DTO.ReporteComparativoDTO;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Evaluacion;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.domain.PuestoCompetencia;
import com.prueba.pruebatp.domain.Reportable;
import com.prueba.pruebatp.domain.ReporteComparativo;
import com.prueba.pruebatp.domain.ResultadoCompetencia;
import com.prueba.pruebatp.domain.Usuario;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Emitir Reporte Comparativo
 */
@Service
public class GestorDeReporte {

    private final GestorDePuestos gestorDePuestos;
    private final IEvaluacionDAO evaluacionDAO;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IResultadoCompetenciaDAO resultadoCompetenciaDAO;
    private final IUsuarioDAO usuarioDAO;

    @Autowired
    public GestorDeReporte(GestorDePuestos gestorDePuestos,
                           IEvaluacionDAO evaluacionDAO,
                           ICuestionarioDAO cuestionarioDAO,
                           IResultadoCompetenciaDAO resultadoCompetenciaDAO,
                           IUsuarioDAO usuarioDAO) {
        this.gestorDePuestos = gestorDePuestos;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.resultadoCompetenciaDAO = resultadoCompetenciaDAO;
        this.usuarioDAO = usuarioDAO;
    }

    // funciones con candidatos evaluados

    /**
     * Los filtros vacíos ("") no filtran. Solo devuelve las funciones que tienen al menos un candidato evaluado
     * (cuestionario COMPLETO), porque son las únicas sobre las que se puede emitir el reporte.
     */
    @Transactional(readOnly = true)
    public List<FuncionEvaluadaDTO> buscarFuncionesConCandidatosEvaluados(String nombre, String empresa) {
        List<FuncionEvaluadaDTO> resultado = new ArrayList<>();
        for (Puesto puesto : gestorDePuestos.buscarPuestos("", nombre == null ? "" : nombre,
                empresa == null ? "" : empresa)) {
            int cantidad = cuestionariosCompletos(puesto.getCodigo()).size();
            if (cantidad > 0) {
                resultado.add(new FuncionEvaluadaDTO(puesto.getCodigo(), puesto.getNombre(),
                        puesto.getNombreEmpresa(), cantidad));
            }
        }
        return resultado;
    }

    // candidatos evaluados en la función

    @Transactional(readOnly = true)
    public List<CandidatoEvaluadoDTO> obtenerCandidatosEvaluados(int codigoPuesto) {
        return cuestionariosCompletos(codigoPuesto).stream()
                .map(c -> {
                    Usuario u = c.getCandidato().getUsuario();
                    return new CandidatoEvaluadoDTO(c.getIdCuestionario(), u.getApellido(), u.getNombre(),
                            u.getTipoDocumento(), u.getNroDocumento(), c.getCandidato().getLegajoCandidato(),
                            c.getFechaFinalizacion());
                })
                .sorted(Comparator.comparing(CandidatoEvaluadoDTO::getApellido)
                        .thenComparing(CandidatoEvaluadoDTO::getNombre))
                .toList();
    }

    // reporte comparativo

    /**
     * Compara, para cada competencia que pide la función, el puntaje requerido (mínimo del puesto) con el obtenido
     * por el candidato en el cuestionario.
     * @param idCuestionario cuestionario del candidato a comparar
     * @param idUsuario      consultor que emite el reporte
     * @return los datos del reporte
     * @throws RecursoNoEncontradoException si no existe el cuestionario o el usuario
     * @throws ValidacionNegocioException   si el cuestionario no está completo (no tiene puntajes)
     */
    @Transactional(readOnly = true)
    public ReporteComparativoDTO generarReporteComparativo(int idCuestionario, int idUsuario) {
        Cuestionario cuestionario = cuestionarioDAO.findById(idCuestionario)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el cuestionario " + idCuestionario));
        if (cuestionario.getEstado() != EstadoCuestionario.COMPLETO) {
            throw new ValidacionNegocioException("El cuestionario " + idCuestionario
                    + " no está completo: no se puede emitir el reporte comparativo");
        }
        Usuario emisor = usuarioDAO.buscarPorId(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario " + idUsuario));

        Puesto puesto = cuestionario.getEvaluacion().getPuesto();
        Usuario candidato = cuestionario.getCandidato().getUsuario();

        Map<Integer, Double> obtenido = new HashMap<>();
        for (ResultadoCompetencia r : resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario)) {
            obtenido.put(r.getCompetencia().getCodigo(), r.getPuntajeObtenido());
        }

        List<FilaComparativaDTO> filas = new ArrayList<>();
        boolean aprobado = true;
        for (PuestoCompetencia pc : puesto.getCompetenciasRequeridas()) {
            FilaComparativaDTO fila = new FilaComparativaDTO(pc.getCompetencia().getNombre(),
                    pc.getPuntajeMinimo(), obtenido.getOrDefault(pc.getCompetencia().getCodigo(), 0.0));
            aprobado &= fila.isCumple();
            filas.add(fila);
        }
        filas.sort(Comparator.comparing(FilaComparativaDTO::getNombreCompetencia));

        ReporteComparativoDTO reporte = new ReporteComparativoDTO();
        reporte.setEmitidoFecha(LocalDate.now());
        reporte.setEmitidoHora(LocalTime.now().truncatedTo(ChronoUnit.SECONDS));
        reporte.setNombreFuncion(puesto.getNombre());
        reporte.setNombreEmpresa(puesto.getNombreEmpresa());
        reporte.setNombreUsuarioEmision(emisor.getNombre() + " " + emisor.getApellido());
        reporte.setDniUsuarioEmision(emisor.getNroDocumento());
        reporte.setNombreCandidato(candidato.getNombre() + " " + candidato.getApellido());
        reporte.setDniCandidato(candidato.getNroDocumento());
        reporte.setAprobado(aprobado && !filas.isEmpty());
        reporte.setFilasCompetencias(filas);
        return reporte;
    }

    // impresión

    /**
     * Arma el reporte comparativo y lo devuelve como página HTML imprimible, para descargar.
     * El gestor trabaja con la interfaz {@link Reportable}; cómo se arma la página lo resuelve
     * {@link ReporteComparativo} con el método plantilla de {@link com.prueba.pruebatp.domain.ReporteHtml}.
     *
     * @throws RecursoNoEncontradoException si no existe el cuestionario o el usuario
     * @throws ValidacionNegocioException   si el cuestionario no está completo
     */
    @Transactional(readOnly = true)
    public ArchivoGenerado emitirReporteComparativo(int idCuestionario, int idUsuario) {
        Reportable reporte = new ReporteComparativo(generarReporteComparativo(idCuestionario, idUsuario));
        return reporte.emitirReporte();
    }


    private List<Cuestionario> cuestionariosCompletos(int codigoPuesto) {
        List<Cuestionario> completos = new ArrayList<>();
        for (Evaluacion e : evaluacionDAO.buscarPorPuesto(codigoPuesto)) {
            for (Cuestionario c : cuestionarioDAO.buscarPorEvaluacion(e.getIdEvaluacion())) {
                if (c.getEstado() == EstadoCuestionario.COMPLETO) {
                    completos.add(c);
                }
            }
        }
        return completos;
    }
}
