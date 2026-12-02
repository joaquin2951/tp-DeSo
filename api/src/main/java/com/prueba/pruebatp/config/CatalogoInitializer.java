package com.prueba.pruebatp.config;

import com.prueba.pruebatp.DAO.IBloqueCuestionarioDAO;
import com.prueba.pruebatp.DAO.ICandidatoDAO;
import com.prueba.pruebatp.DAO.ICompetenciaDAO;
import com.prueba.pruebatp.DAO.IConfiguracionDAO;
import com.prueba.pruebatp.DAO.ICuestionarioDAO;
import com.prueba.pruebatp.DAO.IEvaluacionDAO;
import com.prueba.pruebatp.DAO.IOpcionDeRespuestaDAO;
import com.prueba.pruebatp.DAO.IPreguntaDAO;
import com.prueba.pruebatp.DAO.IPuestoDAO;
import com.prueba.pruebatp.DAO.IUsuarioDAO;
import com.prueba.pruebatp.DTO.BloqueCuestionarioDTO;
import com.prueba.pruebatp.DTO.ClavesCandidatoDTO;
import com.prueba.pruebatp.DTO.PreguntaCuestionarioDTO;
import com.prueba.pruebatp.DTO.RespuestaCandidatoDTO;
import com.prueba.pruebatp.DTO.ResultadoGuardadoBloqueDTO;
import com.prueba.pruebatp.domain.BloqueCuestionario;
import com.prueba.pruebatp.domain.BloquePregunta;
import com.prueba.pruebatp.domain.Competencia;
import com.prueba.pruebatp.domain.ConfiguracionSistema;
import com.prueba.pruebatp.domain.Cuestionario;
import com.prueba.pruebatp.domain.Evaluacion;
import com.prueba.pruebatp.domain.Factor;
import com.prueba.pruebatp.domain.ItemOpcion;
import com.prueba.pruebatp.domain.Opcion;
import com.prueba.pruebatp.domain.OpcionDeRespuesta;
import com.prueba.pruebatp.domain.Pregunta;
import com.prueba.pruebatp.domain.Puesto;
import com.prueba.pruebatp.enums.TipoCompetencia;
import com.prueba.pruebatp.services.GestorDeCuestionario;
import com.prueba.pruebatp.services.GestorDeEvaluaciones;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Datos de demostración del sistema: configuración, conjuntos de opciones de respuesta, competencias con sus
 * factores y preguntas, puestos y evaluaciones ya generadas en todos los estados posibles.
 * Los usuarios (consultor y candidatos) los carga DataInitializer.
 * Se desactiva con app.seed.enabled=false.
 *
 * El catálogo se carga solo si no hay competencias y las evaluaciones solo si no existe la
 * clave DEMO0006. Las evaluaciones no son esenciales: si fallan se registra un aviso y la aplicación arranca igual.
 *
 * CATÁLOGO
 *  - Competencias 1 a 10. "Comunicación" (4) tiene un factor con una sola pregunta y "Atención al cliente" (10)
 *    no tiene factores: no son evaluables (MSG025_03). "Análisis de datos" tiene exactamente 2 preguntas
 *    (caso límite: es evaluable). Hay preguntas con ponderación invertida y una pregunta dada de baja.
 *  - Puestos 1 a 8. Son no evaluables el 3 (Analista Funcional) y el 6 (Atención al Cliente).
 *    El 8 (Programador PHP) está dado de baja.
 *
 * EVALUACIONES (los candidatos 1006 a 1021 vienen de DataInitializer). Para ingresar como candidato:
 * tipo DNI, el número de documento del candidato y la clave.
 *
 *  Puesto 1 - Desarrollador Java, evaluación A:
 *    1006 Castro      COMPLETO (alto)             1007 Benítez   COMPLETO (medio)
 *    1008 Acosta      COMPLETO (no aprobado)      1009 Molina    INCOMPLETO
 *    1010 Herrera     SIN_CONTESTAR               1011 Sosa      ACTIVO vigente         clave DEMO0011
 *  Puesto 2 - Líder de Proyecto:
 *    1012 Ríos        COMPLETO                    1013 Romero    COMPLETO (no aprobado)
 *    1014 Álvarez     EN_PROCESO vigente (1 de 2 bloques respondido)                     clave DEMO0014
 *    1020 Pérez       ACTIVO vencido (>72 h): al ingresar pasa a SIN_CONTESTAR           clave DEMO0020
 *    1021 Gómez       EN_PROCESO vencido: al ingresar pasa a INCOMPLETO                  clave DEMO0021
 *  Puesto 1 - evaluación B (segunda ronda):
 *    1015 Giménez     COMPLETO                    1016 Medina    COMPLETO (no aprobado)
 *    1018 Díaz        ACTIVO con accesos agotados: el ingreso muestra el límite          clave DEMO0018
 *
 *  Libres para probar CU025: 1001 a 1005 y 1017. 1019 está dado de baja (no aparece en la búsqueda).
 *  Puestos sin evaluaciones: 3, 4, 5, 6, 7 y 8.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class CatalogoInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoInitializer.class);

    private static final int[] PESOS_5 = {0, 1, 2, 3, 4};
    private static final int[] PESOS_5_INVERSOS = {4, 3, 2, 1, 0};
    private static final int[] PESOS_4 = {0, 2, 3, 5};

    private final PlatformTransactionManager transactionManager;
    private final IConfiguracionDAO configuracionDAO;
    private final ICompetenciaDAO competenciaDAO;
    private final IOpcionDeRespuestaDAO opcionDeRespuestaDAO;
    private final IPreguntaDAO preguntaDAO;
    private final IPuestoDAO puestoDAO;
    private final IUsuarioDAO usuarioDAO;
    private final ICandidatoDAO candidatoDAO;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IEvaluacionDAO evaluacionDAO;
    private final IBloqueCuestionarioDAO bloqueDAO;
    private final GestorDeEvaluaciones gestorDeEvaluaciones;
    private final GestorDeCuestionario gestorDeCuestionario;

    private final Random azar = new Random(2026);
    private int proximoCodigoFactor = 1;

    @Autowired
    public CatalogoInitializer(PlatformTransactionManager transactionManager,
                               IConfiguracionDAO configuracionDAO,
                               ICompetenciaDAO competenciaDAO,
                               IOpcionDeRespuestaDAO opcionDeRespuestaDAO,
                               IPreguntaDAO preguntaDAO,
                               IPuestoDAO puestoDAO,
                               IUsuarioDAO usuarioDAO,
                               ICandidatoDAO candidatoDAO,
                               ICuestionarioDAO cuestionarioDAO,
                               IEvaluacionDAO evaluacionDAO,
                               IBloqueCuestionarioDAO bloqueDAO,
                               GestorDeEvaluaciones gestorDeEvaluaciones,
                               GestorDeCuestionario gestorDeCuestionario) {
        this.transactionManager = transactionManager;
        this.configuracionDAO = configuracionDAO;
        this.competenciaDAO = competenciaDAO;
        this.opcionDeRespuestaDAO = opcionDeRespuestaDAO;
        this.preguntaDAO = preguntaDAO;
        this.puestoDAO = puestoDAO;
        this.usuarioDAO = usuarioDAO;
        this.candidatoDAO = candidatoDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.bloqueDAO = bloqueDAO;
        this.gestorDeEvaluaciones = gestorDeEvaluaciones;
        this.gestorDeCuestionario = gestorDeCuestionario;
    }

    @Override
    public void run(String... args) {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            sembrarConfiguracion();
            if (competenciaDAO.count() == 0) {
                sembrarCompetenciasYPuestos();
            }
        });
        try {
            tx.executeWithoutResult(status -> sembrarEvaluaciones());
        } catch (Exception e) {
            log.warn("No se pudieron cargar las evaluaciones de demostración", e);
        }
    }


    // Configuración, opciones de respuesta, competencias y puestos
    private void sembrarConfiguracion() {
        if (configuracionDAO.count() > 0) return;
        ConfiguracionSistema c = new ConfiguracionSistema();
        c.setTiempoMaximoCuestionarioMinutos(30);
        c.setAccesosPermitidos(3);
        c.setTiempoMaximoActivoHoras(72);
        c.setPreguntasPorBloque(4);
        c.setTextoInstrucciones("Lea con atención cada pregunta y elija la opción que mejor lo represente. "
                + "No hay respuestas correctas o incorrectas. Debe responder todas las preguntas de un bloque "
                + "para continuar con el siguiente.");
        configuracionDAO.save(c);
    }

    private record P(String nombre, String texto, OpcionDeRespuesta escala, int[] pesos, boolean activa) { }

    private record F(String nombre, List<P> preguntas) { }

    private P p(String nombre, String texto, OpcionDeRespuesta escala) {
        return new P(nombre, texto, escala, escala.getItems().size() == 5 ? PESOS_5 : PESOS_4, true);
    }

    /** Pregunta redactada en sentido negativo: estar de acuerdo vale menos. */
    private P inversa(String nombre, String texto, OpcionDeRespuesta escala) {
        return new P(nombre, texto, escala, PESOS_5_INVERSOS, true);
    }

    private P deBaja(String nombre, String texto, OpcionDeRespuesta escala) {
        return new P(nombre, texto, escala, escala.getItems().size() == 5 ? PESOS_5 : PESOS_4, false);
    }

    private void sembrarCompetenciasYPuestos() {
        OpcionDeRespuesta acuerdo = opcionDeRespuesta("Escala de acuerdo",
                "Grado de acuerdo con una afirmación, de 1 a 5",
                "Totalmente en desacuerdo", "En desacuerdo", "Neutral", "De acuerdo", "Totalmente de acuerdo");
        OpcionDeRespuesta frecuencia = opcionDeRespuesta("Escala de frecuencia",
                "Frecuencia con la que ocurre una conducta",
                "Nunca", "A veces", "Casi siempre", "Siempre");
        OpcionDeRespuesta dominio = opcionDeRespuesta("Nivel de dominio",
                "Nivel de conocimiento o experiencia en una habilidad técnica",
                "Básico", "Intermedio", "Avanzado", "Experto");

        Competencia trabajoEquipo = competencia(1, "Trabajo en equipo", TipoCompetencia.ACTITUDINAL, List.of(
                new F("Colaboración", List.of(
                        p("Ofrezco ayuda a mis compañeros", "Suelo ofrecer ayuda a mis compañeros cuando lo necesitan.", acuerdo),
                        p("Comparto información", "Comparto la información relevante con todo mi equipo.", acuerdo),
                        p("Reconozco logros", "Reconozco públicamente los logros de los demás.", acuerdo))),
                new F("Manejo de conflictos", List.of(
                        p("Escucho posturas opuestas", "Escucho con atención las posturas contrarias a la mía.", acuerdo),
                        p("Busco acuerdos", "Ante un desacuerdo busco una solución que conforme a ambas partes.", acuerdo),
                        p("Mantengo la calma", "Mantengo la calma en discusiones de trabajo.", acuerdo)))));

        Competencia liderazgo = competencia(2, "Liderazgo", TipoCompetencia.ACTITUDINAL, List.of(
                new F("Motivación del equipo", List.of(
                        p("Inspiro al equipo", "Inspiro a otros a dar lo mejor de sí.", acuerdo),
                        p("Delego con confianza", "Delego tareas confiando en las capacidades de mi equipo.", acuerdo),
                        p("Doy devolución", "Doy devoluciones claras y oportunas sobre el desempeño.", acuerdo))),
                new F("Toma de decisiones", List.of(
                        p("Decido con información", "Tomo decisiones basándome en datos concretos.", acuerdo),
                        p("Asumo responsabilidad", "Asumo la responsabilidad de mis decisiones.", acuerdo),
                        p("Decido bajo presión", "Puedo decidir con rapidez cuando la situación lo exige.", acuerdo)))));

        Competencia java = competencia(3, "Desarrollo en Java", TipoCompetencia.TECNICA, List.of(
                new F("Programación orientada a objetos", List.of(
                        p("Diseño clases cohesivas", "Diseño clases con una única responsabilidad bien definida.", acuerdo),
                        p("Uso herencia con criterio", "Prefiero la composición antes que la herencia cuando corresponde.", acuerdo),
                        p("Aplico patrones de diseño", "Reconozco y aplico patrones de diseño habituales.", acuerdo))),
                new F("Persistencia de datos", List.of(
                        p("Modelo bases relacionales", "Puedo modelar un esquema relacional normalizado.", acuerdo),
                        p("Uso un ORM", "Uso un ORM como JPA/Hibernate de forma eficiente.", acuerdo),
                        p("Optimizo consultas", "Identifico y corrijo consultas lentas.", acuerdo)))));

        // un factor con una sola pregunta: la competencia no es evaluable
        Competencia comunicacion = competencia(4, "Comunicación", TipoCompetencia.ACTITUDINAL, List.of(
                new F("Comunicación escrita", List.of(
                        p("Redacto con claridad", "Redacto mensajes claros y sin ambigüedades.", acuerdo)))));

        Competencia adaptabilidad = competencia(5, "Adaptabilidad al cambio", TipoCompetencia.ACTITUDINAL, List.of(
                new F("Apertura al cambio", List.of(
                        p("Acepto cambios de prioridades", "Acepto con buena disposición los cambios de prioridades en mi trabajo.", acuerdo),
                        p("Pruebo nuevas formas de trabajo", "Me animo a probar nuevas herramientas o formas de trabajo.", acuerdo),
                        inversa("Me resisto a los cambios", "Me resulta difícil adaptarme cuando cambian las reglas de trabajo.", acuerdo))),
                new F("Aprendizaje continuo", List.of(
                        p("Busco capacitación", "Busco capacitarme por iniciativa propia.", frecuencia),
                        p("Aprendo de los errores", "Analizo mis errores para no repetirlos.", frecuencia),
                        p("Pido devolución", "Pido devoluciones para mejorar mi desempeño.", frecuencia)))));

        Competencia resultados = competencia(6, "Orientación a resultados", TipoCompetencia.ACTITUDINAL, List.of(
                new F("Planificación y seguimiento", List.of(
                        p("Planifico mis tareas", "Planifico mis tareas antes de comenzar la semana.", frecuencia),
                        p("Cumplo los plazos", "Cumplo en tiempo y forma los plazos acordados.", frecuencia),
                        p("Controlo mi avance", "Controlo periódicamente mi avance contra lo planificado.", frecuencia))),
                new F("Compromiso con objetivos", List.of(
                        p("Me fijo metas", "Me fijo metas concretas y medibles.", frecuencia),
                        p("Persisto ante obstáculos", "Persisto en mis objetivos aunque aparezcan dificultades.", frecuencia),
                        p("Priorizo lo importante", "Priorizo las tareas que más aportan al objetivo.", frecuencia)))));

        Competencia analitico = competencia(7, "Pensamiento analítico", TipoCompetencia.TECNICA, List.of(
                new F("Resolución de problemas", List.of(
                        p("Divido el problema", "Divido los problemas complejos en partes más simples.", acuerdo),
                        p("Busco la causa raíz", "Busco la causa raíz antes de proponer una solución.", acuerdo),
                        inversa("Soluciono sin analizar", "Prefiero aplicar la primera solución que se me ocurre.", acuerdo))),
                // caso límite: exactamente 2 preguntas activas, sigue siendo evaluable
                new F("Análisis de datos", List.of(
                        p("Interpreto indicadores", "Interpreto correctamente tablas e indicadores.", acuerdo),
                        p("Contrasto con datos", "Contrasto mis hipótesis con datos antes de decidir.", acuerdo)))));

        Competencia sql = competencia(8, "Bases de datos SQL", TipoCompetencia.TECNICA, List.of(
                new F("Consultas SQL", List.of(
                        p("Uniones entre tablas", "Mi nivel para escribir consultas con múltiples uniones es:", dominio),
                        p("Agrupaciones y agregados", "Mi nivel con agrupaciones y funciones de agregación es:", dominio),
                        p("Subconsultas", "Mi nivel con subconsultas y expresiones comunes de tabla es:", dominio),
                        deBaja("Funciones de ventana", "Mi nivel con funciones de ventana es:", dominio))),
                new F("Administración y rendimiento", List.of(
                        p("Índices", "Mi nivel para diseñar índices es:", dominio),
                        p("Planes de ejecución", "Mi nivel para interpretar planes de ejecución es:", dominio),
                        p("Transacciones", "Mi nivel para manejar transacciones y aislamiento es:", dominio)))));

        Competencia proyectos = competencia(9, "Gestión de proyectos", TipoCompetencia.TECNICA, List.of(
                new F("Planificación de proyectos", List.of(
                        p("Estimación", "Mi nivel para estimar esfuerzos y plazos es:", dominio),
                        p("Cronograma", "Mi nivel para armar y mantener un cronograma es:", dominio),
                        p("Alcance", "Mi nivel para definir y controlar el alcance es:", dominio))),
                new F("Gestión de riesgos", List.of(
                        p("Identificación de riesgos", "Mi nivel para identificar riesgos de un proyecto es:", dominio),
                        p("Plan de contingencia", "Mi nivel para armar planes de contingencia es:", dominio),
                        p("Seguimiento de riesgos", "Mi nivel para dar seguimiento a los riesgos abiertos es:", dominio)))));

        // sin factores: cualquier puesto que la requiera no se puede evaluar
        Competencia atencion = new Competencia(10, "Atención al cliente",
                "Competencia de demostración sin factores cargados", TipoCompetencia.ACTITUDINAL);
        competenciaDAO.guardar(atencion);

        puesto(1, "Desarrollador Java Semi Senior", "Tecno Sur S.A.", "Desarrollo y mantenimiento de aplicaciones Java.", true,
                new Object[][]{{java, 2.5}, {trabajoEquipo, 2.0}});
        puesto(2, "Líder de Proyecto", "Consultora Litoral S.R.L.", "Conducción de equipos de desarrollo.", true,
                new Object[][]{{liderazgo, 2.5}, {trabajoEquipo, 2.0}});
        puesto(3, "Analista Funcional", "Tecno Sur S.A.", "Relevamiento y documentación de requerimientos.", true,
                new Object[][]{{comunicacion, 2.0}, {trabajoEquipo, 2.0}});
        puesto(4, "Analista de Datos", "Datos Andina S.A.", "Análisis e interpretación de datos del negocio.", true,
                new Object[][]{{analitico, 2.5}, {sql, 2.5}, {resultados, 2.0}});
        puesto(5, "Gerente de Proyectos", "Consultora Litoral S.R.L.", "Gestión integral de la cartera de proyectos.", true,
                new Object[][]{{proyectos, 3.0}, {liderazgo, 2.5}, {adaptabilidad, 2.0}});
        puesto(6, "Representante de Atención al Cliente", "Retail Express S.A.", "Atención de consultas y reclamos.", true,
                new Object[][]{{atencion, 2.0}, {comunicacion, 2.0}});
        puesto(7, "Desarrollador Full Stack", "Tecno Sur S.A.", "Desarrollo de aplicaciones web completas.", true,
                new Object[][]{{java, 3.0}, {sql, 2.5}, {adaptabilidad, 2.0}, {trabajoEquipo, 2.0}});
        puesto(8, "Programador PHP", "Tecno Sur S.A.", "Puesto dado de baja (no aparece para evaluar).", false,
                new Object[][]{{java, 2.0}});
    }

    /** Conjunto de opciones con sus ítems numerados en el orden dado. */
    private OpcionDeRespuesta opcionDeRespuesta(String nombre, String descripcion, String... niveles) {
        OpcionDeRespuesta conjunto = new OpcionDeRespuesta(nombre, descripcion);
        for (int i = 0; i < niveles.length; i++) {
            conjunto.agregarItem(new ItemOpcion(i + 1, niveles[i]));
        }
        opcionDeRespuestaDAO.guardar(conjunto);
        return conjunto;
    }

    private Competencia competencia(int codigo, String nombre, TipoCompetencia tipo, List<F> factores) {
        Competencia comp = new Competencia(codigo, nombre, "Competencia de demostración: " + nombre, tipo);
        int orden = 1;
        for (F f : factores) {
            comp.agregarFactor(new Factor(proximoCodigoFactor++, f.nombre(), "Factor " + f.nombre(), orden++));
        }
        competenciaDAO.guardar(comp); // los factores se guardan en cascada

        for (int i = 0; i < factores.size(); i++) {
            Factor factor = comp.getFactores().get(i);
            for (P p : factores.get(i).preguntas()) {
                Pregunta pregunta = new Pregunta(p.nombre(), p.texto(), null, factor);
                pregunta.setEstaActiva(p.activa());
                List<ItemOpcion> items = p.escala().getItems();
                for (int k = 0; k < items.size(); k++) {
                    new Opcion(pregunta, items.get(k), p.pesos()[k]);
                }
                preguntaDAO.guardar(pregunta); // las opciones se guardan en cascada
            }
        }
        return comp;
    }

    private void puesto(int codigo, String nombre, String empresa, String descripcion, boolean activo,
                        Object[][] competencias) {
        Puesto puesto = new Puesto(codigo, nombre, empresa, descripcion);
        puesto.setEstaActivo(activo);
        for (Object[] c : competencias) {
            puesto.agregarCompetencia((Competencia) c[0], (Double) c[1]);
        }
        puestoDAO.guardar(puesto);
    }


    // Evaluaciones ya generadas
    private enum Tipo {
        COMPLETO, INCOMPLETO, SIN_CONTESTAR,
        ACTIVO_VIGENTE, ACTIVO_VENCIDO, ACTIVO_SIN_ACCESOS,
        EN_PROCESO_VIGENTE, EN_PROCESO_VENCIDO
    }

    /** perfil: competencia (código) -> ponderación promedio hacia la que tienden las respuestas (0 a 4). */
    private record Caso(int legajo, String clave, Tipo tipo, Map<Integer, Double> perfil) { }

    private void sembrarEvaluaciones() {
        if (cuestionarioDAO.existsByClaveAcceso("DEMO0006")) {
            return; // ya está cargado
        }
        if (candidatoDAO.buscarPorLegajo(1006).isEmpty() || candidatoDAO.buscarPorLegajo(1021).isEmpty()) {
            log.warn("Faltan los candidatos de demostración (1006 a 1021): no se cargan evaluaciones");
            return;
        }
        int idAdmin = usuarioDAO.buscarPorNombreUsuario("ADMIN").orElseThrow().getIdUsuario();

        // Puesto 1 (Java: competencia 3, Trabajo en equipo: competencia 1). Mínimos: 2.5 y 2.0
        crearEvaluacion(1, 7, idAdmin, List.of(
                new Caso(1006, "DEMO0006", Tipo.COMPLETO, Map.of(3, 3.7, 1, 3.3)),
                new Caso(1007, "DEMO0007", Tipo.COMPLETO, Map.of(3, 3.0, 1, 2.6)),
                new Caso(1008, "DEMO0008", Tipo.COMPLETO, Map.of(3, 1.8, 1, 3.0)),
                new Caso(1009, "DEMO0009", Tipo.INCOMPLETO, Map.of(3, 3.0, 1, 3.0)),
                new Caso(1010, "DEMO0010", Tipo.SIN_CONTESTAR, Map.of()),
                new Caso(1011, "DEMO0011", Tipo.ACTIVO_VIGENTE, Map.of())));

        // Puesto 2 (Liderazgo: competencia 2). Mínimos: 2.5 y 2.0
        crearEvaluacion(2, 5, idAdmin, List.of(
                new Caso(1012, "DEMO0012", Tipo.COMPLETO, Map.of(2, 3.5, 1, 3.0)),
                new Caso(1013, "DEMO0013", Tipo.COMPLETO, Map.of(2, 2.0, 1, 2.8)),
                new Caso(1014, "DEMO0014", Tipo.EN_PROCESO_VIGENTE, Map.of(2, 3.0, 1, 2.5)),
                new Caso(1020, "DEMO0020", Tipo.ACTIVO_VENCIDO, Map.of()),
                new Caso(1021, "DEMO0021", Tipo.EN_PROCESO_VENCIDO, Map.of(2, 3.0, 1, 3.0))));

        // Segunda evaluación del puesto 1
        crearEvaluacion(1, 3, idAdmin, List.of(
                new Caso(1015, "DEMO0015", Tipo.COMPLETO, Map.of(3, 3.3, 1, 3.0)),
                new Caso(1016, "DEMO0016", Tipo.COMPLETO, Map.of(3, 2.8, 1, 1.2)),
                new Caso(1018, "DEMO0018", Tipo.ACTIVO_SIN_ACCESOS, Map.of())));

        log.info("Datos de demostración: evaluaciones cargadas (claves DEMO00xx, ver DatosDemoInitializer)");
    }

    private void crearEvaluacion(int codigoPuesto, int diasAtras, int idAdmin, List<Caso> casos) {
        List<ClavesCandidatoDTO> claves = casos.stream()
                .map(c -> new ClavesCandidatoDTO("", "", "DNI", "", c.legajo(), c.clave()))
                .toList();
        gestorDeEvaluaciones.generarEvaluacion(claves, codigoPuesto, idAdmin);

        List<Evaluacion> evaluaciones = evaluacionDAO.buscarPorPuesto(codigoPuesto);
        Evaluacion evaluacion = evaluaciones.get(evaluaciones.size() - 1);
        evaluacion.setFechaCreacion(LocalDate.now().minusDays(diasAtras));
        evaluacion.setHoraCreacion(LocalTime.of(9, 0));
        evaluacionDAO.guardar(evaluacion);

        for (Caso caso : casos) {
            procesar(caso, diasAtras);
        }
    }

    private void procesar(Caso caso, int diasAtras) {
        Cuestionario q = cuestionarioDAO.buscarActivoPorCandidato(caso.legajo()).orElseThrow();
        int id = q.getIdCuestionario();
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime creacion = LocalDate.now().minusDays(diasAtras).atTime(9, 0);
        LocalDateTime inicioHistorico = LocalDate.now().minusDays(diasAtras - 1L)
                .atTime(10 + azar.nextInt(6), azar.nextInt(60));

        switch (caso.tipo()) {
            case COMPLETO -> {
                responder(id, caso.perfil(), -1);
                gestorDeCuestionario.finalizarCuestionario(id);
                fechar(q, creacion, inicioHistorico, inicioHistorico.plusMinutes(12 + azar.nextInt(14)), 1);
            }
            case INCOMPLETO -> {
                responder(id, caso.perfil(), 1);
                gestorDeCuestionario.finalizarCuestionario(id); // faltan bloques: queda INCOMPLETO
                fechar(q, creacion, inicioHistorico, inicioHistorico.plusMinutes(q.getTiempoMaximoMinutos()), 2);
            }
            case SIN_CONTESTAR -> {
                // Se vence por el patrón State, igual que en el proceso de finalización (CU032)
                fecharCreacion(q, creacion);
                ConfiguracionSistema configuracion = configuracionDAO.obtener();
                q.vencerSiCorresponde(configuracion,
                        creacion.plusHours(configuracion.getTiempoMaximoActivoHoras()).plusMinutes(1));
            }
            case ACTIVO_VIGENTE -> fecharCreacion(q, ahora.minusHours(1));
            case ACTIVO_VENCIDO -> fecharCreacion(q, ahora.minusDays(5));
            case ACTIVO_SIN_ACCESOS -> {
                fecharCreacion(q, ahora.minusHours(1));
                q.setCantidadAccesos(q.getAccesosPermitidos());
                q.setFechaHoraUltimoIngreso(ahora.minusMinutes(10));
            }
            case EN_PROCESO_VIGENTE -> {
                responder(id, caso.perfil(), 1);
                fecharCreacion(q, ahora.minusHours(1));
                ponerInicio(q, ahora.minusMinutes(5));
            }
            case EN_PROCESO_VENCIDO -> {
                responder(id, caso.perfil(), 1);
                fecharCreacion(q, ahora.minusHours(6));
                ponerInicio(q, ahora.minusMinutes(q.getTiempoMaximoMinutos() + 90L));
            }
        }
        cuestionarioDAO.modificar(q);
    }

    /** Inicia el cuestionario como lo haría el candidato y responde hasta maxBloques (-1 = todos). */
    private void responder(int idCuestionario, Map<Integer, Double> perfil, int maxBloques) {
        BloqueCuestionarioDTO bloque = gestorDeCuestionario.iniciarCuestionario(idCuestionario);
        int respondidos = 0;
        while (bloque != null && (maxBloques < 0 || respondidos < maxBloques)) {
            List<RespuestaCandidatoDTO> respuestas = elegirRespuestas(idCuestionario, bloque, perfil);
            ResultadoGuardadoBloqueDTO resultado = gestorDeCuestionario.guardarRespuestasBloque(
                    idCuestionario, bloque.getNumeroBloque(), respuestas);
            respondidos++;
            bloque = resultado.getSiguienteBloque();
        }
    }

    // Elige, para cada pregunta, la opción cuya ponderación está más cerca del nivel objetivo del perfil
    private List<RespuestaCandidatoDTO> elegirRespuestas(int idCuestionario, BloqueCuestionarioDTO bloque,
                                                         Map<Integer, Double> perfil) {
        Map<Integer, BloquePregunta> porId = new HashMap<>();
        for (BloqueCuestionario b : bloqueDAO.buscarPorCuestionario(idCuestionario)) {
            for (BloquePregunta bp : b.getPreguntas()) {
                porId.put(bp.getIdBloquePregunta(), bp);
            }
        }

        List<RespuestaCandidatoDTO> respuestas = new ArrayList<>();
        for (PreguntaCuestionarioDTO dto : bloque.getPreguntas()) {
            BloquePregunta bp = porId.get(dto.getIdBloquePregunta());
            int competencia = bp.getPregunta().getFactor().getCompetencia().getCodigo();
            final double objetivo = perfil.getOrDefault(competencia, 2.5) + (azar.nextDouble() - 0.5) * 0.8;
            Opcion elegida = bp.getPregunta().getOpciones().stream()
                    .filter(Opcion::isEstaActiva)
                    .min(Comparator.comparingDouble(o -> Math.abs(o.getPonderacion() - objetivo)))
                    .orElseThrow();
            respuestas.add(new RespuestaCandidatoDTO(dto.getIdBloquePregunta(), elegida.getIdOpcion()));
        }
        return respuestas;
    }

    //fechas históricas
    private void fecharCreacion(Cuestionario q, LocalDateTime creacion) {
        q.setFechaCreacion(creacion.toLocalDate());
        q.setHoraCreacion(creacion.toLocalTime());
    }

    private void ponerInicio(Cuestionario q, LocalDateTime inicio) {
        q.setFechaHoraInicio(inicio);
        q.setFechaHoraUltimoIngreso(inicio);
        q.setCantidadAccesos(1);
        repartirRespuestas(q, inicio, inicio.plusMinutes(4));
    }

    private void fechar(Cuestionario q, LocalDateTime creacion, LocalDateTime inicio, LocalDateTime fin, int accesos) {
        fecharCreacion(q, creacion);
        q.setFechaHoraInicio(inicio);
        q.setFechaHoraUltimoIngreso(inicio);
        q.setCantidadAccesos(accesos);
        q.setFechaFinalizacion(fin.toLocalDate());
        q.setHoraFinalizacion(fin.toLocalTime());
        q.setFechaHoraCambioEstado(fin);
        repartirRespuestas(q, inicio, fin);
    }

    //Reparte la hora de las respuestas entre el inicio y el fin, para que no queden todas "ahora"
    private void repartirRespuestas(Cuestionario q, LocalDateTime inicio, LocalDateTime fin) {
        List<BloquePregunta> respondidas = new ArrayList<>();
        for (BloqueCuestionario b : bloqueDAO.buscarPorCuestionario(q.getIdCuestionario())) {
            for (BloquePregunta bp : b.getPreguntas()) {
                if (bp.getRespuesta() != null) {
                    respondidas.add(bp);
                }
            }
        }
        long minutos = Math.max(1, java.time.Duration.between(inicio, fin).toMinutes());
        for (int i = 0; i < respondidas.size(); i++) {
            respondidas.get(i).getRespuesta()
                    .setFechaHoraRespuesta(inicio.plusMinutes(minutos * (i + 1) / (respondidas.size() + 1)));
        }
    }
}
