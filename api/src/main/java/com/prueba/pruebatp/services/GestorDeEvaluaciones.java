package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IConfiguracionDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IEvaluacionDAO;
import com.prueba.pruebatp.DTO.CandidatoDTO;
import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import com.prueba.pruebatp.DTO.CompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoCompetenciaDTO;
import com.prueba.pruebatp.DTO.PuestoDTO;
import com.prueba.pruebatp.domain.Candidato;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.ConfiguracionSistema;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Evaluacion;
import com.prueba.pruebatp.domain.Exportable;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.domain.PuestoCompetencia;
import com.prueba.pruebatp.domain.Usuario;
import com.prueba.pruebatp.enums.EstadoCuestionario;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class GestorDeEvaluaciones {

    private static final int LONGITUD_CLAVE = 8;
    private static final int MINIMO_PREGUNTAS_POR_FACTOR = 2;
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final String DIGITOS = "23456789";
    private static final String CARACTERES_CLAVE = LETRAS + DIGITOS;

    private final SecureRandom azar = new SecureRandom();

    private final GestorDeCandidatos gestorDeCandidatos;
    private final GestorDePuestos gestorDePuestos;
    private final GestorDeFactores gestorDeFactores;
    private final GestorDePreguntas gestorDePreguntas;
    private final GestorDeAuditoria gestorDeAuditoria;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IEvaluacionDAO evaluacionDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final Exportable exportable;

    @Autowired
    public GestorDeEvaluaciones(GestorDeCandidatos gestorDeCandidatos,
                                GestorDePuestos gestorDePuestos,
                                GestorDeFactores gestorDeFactores,
                                GestorDePreguntas gestorDePreguntas,
                                GestorDeAuditoria gestorDeAuditoria,
                                ICuestionarioDAO cuestionarioDAO,
                                IEvaluacionDAO evaluacionDAO,
                                IConfiguracionDAO configuracionDAO,
                                Exportable exportable) {
        this.gestorDeCandidatos = gestorDeCandidatos;
        this.gestorDePuestos = gestorDePuestos;
        this.gestorDeFactores = gestorDeFactores;
        this.gestorDePreguntas = gestorDePreguntas;
        this.gestorDeAuditoria = gestorDeAuditoria;
        this.cuestionarioDAO = cuestionarioDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.configuracionDAO = configuracionDAO;
        this.exportable = exportable;
    }

    //busqueda de candidatos

    @Transactional(readOnly = true)
    public List<CandidatoDTO> buscarCandidatosParaEvaluar(String nombre, String apellido, String nroCandidato) {
        return gestorDeCandidatos.buscarCandidatos(nombre, apellido, nroCandidato).stream()
                .filter(Candidato::isEstaActivo)
                .map(c -> new CandidatoDTO(c.getLegajoCandidato(),
                        c.getUsuario().getNombre(), c.getUsuario().getApellido()))
                .toList();
    }

    /** Devuelve los candidatos que ya tienen un cuestionario activo o en proceso. */
    @Transactional(readOnly = true)
    public List<CandidatoDTO> verificarCuestionariosActivos(List<CandidatoDTO> candidatos) {
        return candidatos.stream()
                .filter(c -> cuestionarioDAO.buscarActivoPorCandidato(c.getLegajo()).isPresent())
                .toList();
    }

    //seleccion del puesto

    @Transactional(readOnly = true)
    public List<PuestoDTO> obtenerPuestos() {
        return gestorDePuestos.buscarPuestos("", "", "").stream()
                .filter(Puesto::isEstaActivo)
                .map(this::aDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public PuestoDTO seleccionarPuesto(int codigoPuesto) {
        return aDTO(gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto));
    }

    /**
     * Devuelve las competencias del puesto que NO se pueden evaluar: las que no tienen ningún factor activo
     * con al menos 2 preguntas activas (se sortean 2 por factor). Los factores con menos de 2 preguntas
     * no impiden evaluar la competencia: simplemente no entran en el cuestionario.
     */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> verificarCompetenciasEvaluables(int codigoPuesto) {
        Puesto puesto = gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto);
        List<CompetenciaDTO> noEvaluables = new ArrayList<>();

        for (PuestoCompetencia pc : puesto.getCompetenciasRequeridas()) {
            Competencia competencia = pc.getCompetencia();
            List<Factor> factores = gestorDeFactores.buscarFactoresPorCompetencia(competencia.getCodigo()).stream()
                    .filter(Factor::isEstaActivo)
                    .toList();

            boolean evaluable = false;
            for (Factor factor : factores) {
                if (gestorDePreguntas.buscarPreguntasPorFactor(factor.getCodigo()).size()
                        >= MINIMO_PREGUNTAS_POR_FACTOR) {
                    evaluable = true;
                    break;
                }
            }
            if (!evaluable) {
                noEvaluables.add(new CompetenciaDTO(competencia.getCodigo(), competencia.getNombre(),
                        competencia.getDescripcion()));
            }
        }
        return noEvaluables;
    }

    //claves y generacion

    /** Genera una clave para cada candidato. */
    @Transactional(readOnly = true)
    public List<ClavesCandidatoDTO> generarClaves(List<CandidatoDTO> candidatos) {
        Set<String> usadas = new HashSet<>();
        List<ClavesCandidatoDTO> claves = new ArrayList<>();
        for (CandidatoDTO dto : candidatos) {
            Candidato candidato = gestorDeCandidatos.obtenerCandidato(dto.getLegajo());
            Usuario usuario = candidato.getUsuario();
            claves.add(new ClavesCandidatoDTO(usuario.getApellido(), usuario.getNombre(),
                    usuario.getTipoDocumento(), usuario.getNroDocumento(),
                    candidato.getLegajoCandidato(), generarClaveUnica(usadas)));
        }
        return claves;
    }

    /** Crea la evaluación del puesto con un cuestionario ACTIVO por candidato y la clave recibida. */
    @Transactional
    public void generarEvaluacion(List<ClavesCandidatoDTO> claves, int codigoPuesto, int idUsuario) {
        Puesto puesto = gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto);

        if (!verificarCompetenciasEvaluables(codigoPuesto).isEmpty()) {
            throw new ValidacionNegocioException("El puesto tiene competencias que no pueden ser evaluadas.");
        }

        List<Evaluacion> evaluacionesPrevias = evaluacionDAO.buscarPorPuesto(codigoPuesto);
        ConfiguracionSistema configuracion = configuracionDAO.obtener();

        Evaluacion evaluacion = new Evaluacion(evaluacionesPrevias.size() + 1, puesto);

        for (ClavesCandidatoDTO clave : claves) {
            if (cuestionarioDAO.buscarActivoPorCandidato(clave.getNroCandidato()).isPresent()) {
                throw new ValidacionNegocioException("El candidato " + clave.getNroCandidato() + " ya tiene un cuestionario activo.");
            }

            Candidato candidato = gestorDeCandidatos.obtenerCandidato(clave.getNroCandidato());
            new Cuestionario(clave.getClaveAcceso(), EstadoCuestionario.ACTIVO, candidato, evaluacion,
                    configuracion.getAccesosPermitidos(), configuracion.getTiempoMaximoCuestionarioMinutos());
        }

        evaluacionDAO.guardar(evaluacion); // persiste la evaluación y sus cuestionarios (composición)
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Evaluacion", evaluacion.getIdEvaluacion());
    }

    /** @param ruta ruta completa del archivo Excel a generar */
    public void exportarListaCandidatosConClaves(List<ClavesCandidatoDTO> datos, String ruta) {
        exportable.exportarListaCandidatos(datos, ruta);
    }


    // 8 caracteres aleatorios con al menos una letra y un dígito, sin repetirse en la lista ni en la base
    private String generarClaveUnica(Set<String> usadasEnLaLista) {
        String clave;
        do {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < LONGITUD_CLAVE; i++) {
                sb.append(CARACTERES_CLAVE.charAt(azar.nextInt(CARACTERES_CLAVE.length())));
            }
            clave = sb.toString();
        } while (!tieneLetraYDigito(clave)
                || usadasEnLaLista.contains(clave)
                || cuestionarioDAO.existsByClaveAcceso(clave));
        usadasEnLaLista.add(clave);
        return clave;
    }

    private boolean tieneLetraYDigito(String clave) {
        boolean letra = false;
        boolean digito = false;
        for (char c : clave.toCharArray()) {
            if (Character.isLetter(c)) letra = true;
            if (Character.isDigit(c)) digito = true;
        }
        return letra && digito;
    }

    private PuestoDTO aDTO(Puesto puesto) {
        List<PuestoCompetenciaDTO> competencias = puesto.getCompetenciasRequeridas().stream()
                .map(pc -> new PuestoCompetenciaDTO(pc.getCompetencia().getCodigo(),
                        pc.getCompetencia().getNombre(), pc.getPuntajeMinimo()))
                .toList();
        return new PuestoDTO(puesto.getCodigo(), puesto.getNombre(), puesto.getDescripcion(),
                puesto.getNombreEmpresa(), competencias);
    }
}
