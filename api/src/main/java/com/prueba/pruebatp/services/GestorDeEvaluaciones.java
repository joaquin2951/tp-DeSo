package com.prueba.pruebatp.services;

import com.prueba.pruebatp.DAO.IConfiguracionDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IEvaluacionDAO;
import com.prueba.pruebatp.DTO.*;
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
import com.prueba.pruebatp.exception.RecursoNoEncontradoException;
import com.prueba.pruebatp.exception.ValidacionNegocioException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class GestorDeEvaluaciones {

    private static final int LONGITUD_CLAVE = 8;
    private static final int MINIMO_PREGUNTAS_POR_FACTOR = 2;
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final String DIGITOS = "23456789";
    private static final String CARACTERES_CLAVE = LETRAS + DIGITOS;
    private static final Pattern FORMATO_CLAVE = Pattern.compile("[A-Za-z0-9]{" + LONGITUD_CLAVE + "}");

    
    static final String MSG025_01 = "No ha seleccionado ningún candidato. Para continuar, seleccione al menos uno.";
    static final String MSG025_02 = "Existen uno o más candidatos que tienen un cuestionario activo o en proceso: %s. "
            + "Para continuar, quítelos de la grilla candidatos a evaluar.";
    static final String MSG025_03 = "Las siguientes competencias no pueden ser evaluadas: %s.";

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

    /**
     * Devuelve los candidatos que ya tienen un cuestionario activo o en proceso
     * @throws ValidacionNegocioException si no hay candidatos
     */
    @Transactional(readOnly = true)
    public List<CandidatoDTO> verificarCuestionariosActivos(List<CandidatoDTO> candidatos) {
        if (candidatos == null || candidatos.isEmpty()) {
            throw new ValidacionNegocioException(MSG025_01);
        }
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

    /** @throws RecursoNoEncontradoException si el puesto no existe o está dado de baja */
    @Transactional(readOnly = true)
    public PuestoDTO seleccionarPuesto(int codigoPuesto) {
        return aDTO(puestoActivo(codigoPuesto));
    }

    /**
     * Devuelve las competencias del puesto que NO se pueden evaluar: las que no tienen ningún factor activo
     * con al menos 2 preguntas activas (se sortean 2 por factor). Los factores con menos de 2 preguntas
     * no impiden evaluar la competencia: simplemente no entran en el cuestionario.
     *
     * @throws RecursoNoEncontradoException si el puesto no existe o está dado de baja
     */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> verificarCompetenciasEvaluables(int codigoPuesto) {
        return competenciasNoEvaluables(puestoActivo(codigoPuesto));
    }

    private List<CompetenciaDTO> competenciasNoEvaluables(Puesto puesto) {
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

    /**
     * Genera una clave para cada candidato
     * @throws ValidacionNegocioException   si no hay candidatos o alguno está repetido
     * @throws RecursoNoEncontradoException si un candidato no existe o está dado de baja
     */
    @Transactional(readOnly = true)
    public List<ClavesCandidatoDTO> generarClaves(List<CandidatoDTO> candidatos) {
        if (candidatos == null || candidatos.isEmpty()) {
            throw new ValidacionNegocioException(MSG025_01);
        }
        Set<String> usadas = new HashSet<>();
        Set<Integer> legajos = new HashSet<>();
        List<ClavesCandidatoDTO> claves = new ArrayList<>();
        for (CandidatoDTO dto : candidatos) {
            Candidato candidato = candidatoActivo(dto.getLegajo());
            if (!legajos.add(candidato.getLegajoCandidato())) {
                throw new ValidacionNegocioException(mensajeCandidatoRepetido(candidato));
            }
            Usuario usuario = candidato.getUsuario();
            claves.add(new ClavesCandidatoDTO(usuario.getApellido(), usuario.getNombre(),
                    usuario.getTipoDocumento(), usuario.getNroDocumento(),
                    candidato.getLegajoCandidato(), generarClaveUnica(usadas)));
        }
        return claves;
    }

    /**
     * Crea la evaluación del puesto con un cuestionario ACTIVO por candidato y la clave recibida.
     * Por la API se puede llegar acá sin pasar por los pasos anteriores, así que se vuelve a validar todo
     * antes de crear nada.
     *
     * @throws ValidacionNegocioException   si no hay candidatos, alguno está repetido, alguno ya tiene
     *                                      un cuestionario activo o en proceso, el puesto tiene
     *                                      competencias no evaluables o una clave es inválida, está
     *                                      repetida o ya está en uso
     * @throws RecursoNoEncontradoException si el puesto o un candidato no existe o está dado de baja
     */
    @Transactional
    public void generarEvaluacion(List<ClavesCandidatoDTO> claves, int codigoPuesto, int idUsuario) {
        if (claves == null || claves.isEmpty()) {
            throw new ValidacionNegocioException(MSG025_01);
        }
        Puesto puesto = puestoActivo(codigoPuesto);

        List<CompetenciaDTO> noEvaluables = competenciasNoEvaluables(puesto);
        if (!noEvaluables.isEmpty()) {
            throw new ValidacionNegocioException(String.format(MSG025_03, noEvaluables.stream()
                    .map(CompetenciaDTO::getNombre).collect(Collectors.joining(", "))));
        }

        List<Candidato> candidatos = validarCandidatosYClaves(claves);

        List<Evaluacion> evaluacionesPrevias = evaluacionDAO.buscarPorPuesto(codigoPuesto);
        ConfiguracionSistema configuracion = configuracionDAO.obtener();

        Evaluacion evaluacion = new Evaluacion(evaluacionesPrevias.size() + 1, puesto);

        for (int i = 0; i < claves.size(); i++) {
            new Cuestionario(claves.get(i).getClaveAcceso(), EstadoCuestionario.ACTIVO, candidatos.get(i), evaluacion,
                    configuracion.getAccesosPermitidos(), configuracion.getTiempoMaximoCuestionarioMinutos());
        }

        evaluacionDAO.guardar(evaluacion); // persiste la evaluación y sus cuestionarios (composición)
        gestorDeAuditoria.registrar(idUsuario, "ALTA", "Evaluacion", evaluacion.getIdEvaluacion());
    }

    /**
     * Genera en memoria un archivo Excel (.xls) con la lista de candidatos y sus claves de acceso, listo para
     * descargar. El nombre del archivo sigue el formato {@code aaaa-mm-dd-hh-mm-NombreFuncion.xls}: al nombre del
     * puesto se le sacan los acentos y lo que no sea letra, número, guion o guion bajo pasa a ser "_".
     * Por ejemplo, "Analista de Información" queda {@code Analista_de_Informacion}.
     *
     * @param datos        candidatos con sus claves de acceso
     * @param codigoPuesto código del puesto evaluado, usado para obtener el nombre de la función en el archivo
     * @return archivo generado con nombre, tipo MIME {@code application/vnd.ms-excel} y contenido en bytes
     * @throws ValidacionNegocioException   si no hay candidatos en la lista
     * @throws RecursoNoEncontradoException si el puesto no existe o está dado de baja
     */
    @Transactional(readOnly = true)
    public ArchivoGenerado exportarListaCandidatosConClaves(List<ClavesCandidatoDTO> datos, int codigoPuesto) {
        if(datos == null || datos.isEmpty()){
            throw new ValidacionNegocioException(MSG025_01);
        }
        Puesto puesto = puestoActivo(codigoPuesto);
        String funcion = Normalizer.normalize(puesto.getNombre(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")               // á -> a, ñ -> n
                .replaceAll("[^a-zA-Z0-9_-]+", "_");
        String nombre = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"))
                + "-" + funcion + ".xls";
        return new ArchivoGenerado(nombre, "application/vnd.ms-excel", exportable.exportarListaCandidatos(datos));
    }

    /**
     * Devuelve los candidatos de las claves, en el mismo orden. Controla que existan y estén activos, que no se
     * repitan, que las claves sean de 8 letras o números y no estén repetidas ni en uso, y que ninguno tenga un
     * cuestionario activo o en proceso. Los candidatos con cuestionario se informan todos juntos
     */
    private List<Candidato> validarCandidatosYClaves(List<ClavesCandidatoDTO> claves) {
        List<Candidato> candidatos = new ArrayList<>();
        Set<Integer> legajos = new HashSet<>();
        Set<String> clavesDeLaLista = new HashSet<>();
        List<String> conCuestionarioActivo = new ArrayList<>();

        for (ClavesCandidatoDTO dato : claves) {
            Candidato candidato = candidatoActivo(dato.getNroCandidato());
            if (!legajos.add(candidato.getLegajoCandidato())) {
                throw new ValidacionNegocioException(mensajeCandidatoRepetido(candidato));
            }

            String clave = dato.getClaveAcceso();
            if (clave == null || !FORMATO_CLAVE.matcher(clave).matches()) {
                throw new ValidacionNegocioException("La clave de acceso de " + nombreParaMensaje(candidato)
                        + " debe tener " + LONGITUD_CLAVE + " letras o números.");
            }
            if (!clavesDeLaLista.add(clave)) {
                throw new ValidacionNegocioException("La clave de acceso de " + nombreParaMensaje(candidato)
                        + " está repetida en la lista. Vuelva a generar las claves.");
            }
            if (cuestionarioDAO.existsByClaveAcceso(clave)) {
                throw new ValidacionNegocioException("La clave de acceso de " + nombreParaMensaje(candidato)
                        + " ya está en uso. Vuelva a generar las claves.");
            }

            if (cuestionarioDAO.buscarActivoPorCandidato(candidato.getLegajoCandidato()).isPresent()) {
                conCuestionarioActivo.add(nombreParaMensaje(candidato));
            }
            candidatos.add(candidato);
        }

        if (!conCuestionarioActivo.isEmpty()) {
            throw new ValidacionNegocioException(String.format(MSG025_02, String.join("; ", conCuestionarioActivo)));
        }
        return candidatos;
    }

    /** Para el usuario, un puesto dado de baja ya no existe (igual que en GestorDePuestos). */
    private Puesto puestoActivo(int codigoPuesto) {
        Puesto puesto = gestorDePuestos.buscarPuestoPorCodigo(codigoPuesto);
        if (!puesto.isEstaActivo()) {
            throw new RecursoNoEncontradoException("El puesto " + codigoPuesto + " está dado de baja");
        }
        return puesto;
    }

    /** Un candidato dado de baja no se puede evaluar (la búsqueda ya no lo muestra). */
    private Candidato candidatoActivo(int legajo) {
        Candidato candidato = gestorDeCandidatos.obtenerCandidato(legajo);
        if (!candidato.isEstaActivo()) {
            throw new RecursoNoEncontradoException("El candidato " + legajo + " está dado de baja");
        }
        return candidato;
    }

    private String mensajeCandidatoRepetido(Candidato candidato) {
        return "El candidato " + nombreParaMensaje(candidato) + " está más de una vez en la lista.";
    }

    // "Apellido, Nombre (nro. 12)"
    private String nombreParaMensaje(Candidato candidato) {
        Usuario usuario = candidato.getUsuario();
        return usuario.getApellido() + ", " + usuario.getNombre() + " (nro. " + candidato.getLegajoCandidato() + ")";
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
