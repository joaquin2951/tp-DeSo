/**
 * Tipos de los datos que se intercambian con la API
 */

/** TipoDeLogueo */
export type Rol = "CONSULTOR" | "CANDIDATO";

/** ErrorRespuestaDTO: cuerpo de todas las respuestas de error de la API. */
export interface ErrorRespuesta {
  estado: number;
  error: string;
  mensaje: string;
  ruta: string;
  fechaHora: string;
  /** Errores por campo cuando falla la validación (@Valid). Vacío en otro caso. */
  campos: Record<string, string>;
}

//Autenticación

/** LoginConsultorRequest */
export interface LoginConsultorRequest {
  usuario: string;
  contrasenia: string;
}

export const TIPOS_DOCUMENTO = ["DNI", "LE", "LC", "PP"] as const;
export type TipoDocumento = (typeof TIPOS_DOCUMENTO)[number];

/** LoginCandidatoRequest */
export interface LoginCandidatoRequest {
  tipoDocumento: TipoDocumento;
  nroDocumento: string;
  clave: string;
}

/** LoginResponse */
export interface LoginResponse {
  token: string;
  rol: Rol;
  /** idUsuario del consultor o legajo del candidato. */
  id: number;
  nombre: string;
  apellido: string;
  /** Vencimiento del token (ISO-8601). */
  expiraEn: string;
}

//Competencias

export type TipoCompetencia = "TECNICA" | "ACTITUDINAL";

/** CompetenciaRequest */
export interface CompetenciaRequest{
  codigo: number;
  nombre: string;
  descripcion: string | null;
  tipo: TipoCompetencia;
}

/** CompetenciaDTO */
export interface CompetenciaDTO {
  codigo: number;
  nombre: string;
  descripcion: string | null;
  tipo: TipoCompetencia | null;
}

//Puestos
/** PuestoCompetenciaDTO */
export interface PuestoCompetenciaDTO {
  codigoCompetencia: number;
  nombreCompetencia: string;
  puntajeMinimo: number;
}

/** PuestoDTO */
export interface PuestoDTO {
  codigo: number;
  nombre: string;
  descripcion: string | null;
  nombreEmpresa: string;
  competencias: PuestoCompetenciaDTO[];
}

/** PuestoCompetenciaRequest */
export interface PuestoCompetenciaRequest {
  codigoCompetencia: number;
  puntajeMinimo: number;
}

/** PuestoRequest */
export interface PuestoRequest {
  codigo: number;
  nombre: string;
  descripcion: string | null;
  empresa: string;
  competencias: PuestoCompetenciaRequest[];
}

/** Filtros de GET /api/puestos. Vacíos o ausentes no filtran. */
export interface FiltrosPuesto {
  codigo?: string;
  nombre?: string;
  empresa?: string;
}

//Cuestionario del candidato

export type EstadoCuestionario = "ACTIVO" | "EN_PROCESO" | "COMPLETO" | "INCOMPLETO" | "SIN_CONTESTAR";

/** CuestionarioDTO: lo que devuelve POST /api/cuestionario/ingreso. */
export interface CuestionarioDTO {
  idCuestionario: number;
  estado: EstadoCuestionario;
  tiempoMaximoMinutos: number;
  /** INCOMPLETO: cuándo hizo el intento. SIN_CONTESTAR: hasta cuándo tenía para empezarlo. Si no, null. */
  fechaReferencia: string | null;
  segundosRestantes: number;
  textoInstrucciones: string | null;
}

/** OpcionCuestionarioDTO */
export interface OpcionCuestionarioDTO {
  idOpcion: number;
  descripcion: string;
}

/** PreguntaCuestionarioDTO */
export interface PreguntaCuestionarioDTO {
  idBloquePregunta: number;
  orden: number;
  texto: string;
  descripcion: string | null;
  opciones: OpcionCuestionarioDTO[];
}

/** BloqueCuestionarioDTO */
export interface BloqueCuestionarioDTO {
  idCuestionario: number;
  numeroBloque: number;
  totalBloques: number;
  esUltimoBloque: boolean;
  segundosRestantes: number;
  preguntas: PreguntaCuestionarioDTO[];
}

/** RespuestaRequest */
export interface RespuestaRequest {
  idBloquePregunta: number;
  idOpcion: number;
}

/** ResultadoGuardadoBloqueDTO */
export interface ResultadoGuardadoBloqueDTO {
  preguntasSinResponder: boolean;
  /** null si el bloque guardado era el último. */
  siguienteBloque: BloqueCuestionarioDTO | null;
}

//Reporte comparativo

/** FuncionEvaluadaDTO */
export interface FuncionEvaluadaDTO {
  codigo: number;
  nombre: string;
  nombreEmpresa: string;
  cantidadCandidatosEvaluados: number;
}

/** CandidatoEvaluadoDTO */
export interface CandidatoEvaluadoDTO {
  /** Cuestionario a comparar: identifica el reporte. */
  idCuestionario: number;
  apellido: string;
  nombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  nroCandidato: number;
  /** "aaaa-mm-dd" */
  fechaFinalizacion: string | null;
}

/** FilaComparativaDTO: una competencia */
export interface FilaComparativaDTO {
  nombreCompetencia: string;
  puntajeRequerido: number;
  puntajeObtenido: number;
  diferencia: number;
  cumple: boolean;
  total: boolean;
}

/** ReporteComparativoDTO */
export interface ReporteComparativoDTO {
  /** "aaaa-mm-dd" y "hh:mm:ss" */
  emitidoFecha: string;
  emitidoHora: string;
  nombreFuncion: string;
  nombreEmpresa: string;
  nombreUsuarioEmision: string;
  dniUsuarioEmision: string;
  nombreCandidato: string;
  dniCandidato: string;
  aprobado: boolean;
  filasCompetencias: FilaComparativaDTO[];
  filaTotal: FilaComparativaDTO;
}

//Orden de merito

/** PuestoOrdenMeritoDTO */
export interface PuestoOrdenMeritoDTO {
  codigo: number;
  nombre: string;
  nombreEmpresa: string;
  /** "Apellido, Nombre" de cada candidato evaluado para el puesto. */
  candidatos: string[];
  /** "Evaluación N" de las que tienen al menos un cuestionario completo. */
  evaluacionesCompletas: string[];
}

/** EvaluacionDTO */
export interface EvaluacionDTO {
  idEvaluacion: number;
  nroEvaluacion: number;
  nombrePuesto: string;
  fechaCreacion: string;
  cantidadCuestionarios: number;
}

/** Estado final de una línea: APROBADO / NO_APROBADO, o el estado del cuestionario si no está completo. */
export type EstadoFinal = "APROBADO" | "NO_APROBADO" | "ACTIVO" | "EN_PROCESO" | "INCOMPLETO" | "SIN_CONTESTAR";

/** LineaOrdenDeMeritoDTO */
export interface LineaOrdenDeMeritoDTO {
  /** 1, 2, 3… dentro de aprobados y de no aprobados; 0 en el resto. */
  posicionRanking: number;
  tipoDocumento: string;
  nroDocumento: string;
  nombreCandidato: string;
  apellidoCandidato: string;
  /** 0 a 100 y null si el cuestionario no está completo. */
  puntajeFinal: number | null;
  estadoFinal: EstadoFinal;
  fechaInicio: string | null;
  fechaFin: string | null;
  fechaUltimoIngreso: string | null;
  accesos: number;
}

/** OrdenDeMeritoDTO */
export interface OrdenDeMeritoDTO {
  codigoPuesto: number;
  nombrePuesto: string;
  nombreEmpresa: string;
  fechaGeneracion: string;
  cantidadPostulantes: number;
  /** "Evaluación N - dd/mm/aaaa" */
  evaluaciones: string[];
  lineasRanking: LineaOrdenDeMeritoDTO[];
}

/** OrdenDeMeritoRequest */
export interface OrdenDeMeritoRequest {
  codigoPuesto: number;
  idsEvaluacion: number[];
}

// ---- Evaluar candidatos (CU25) ----

/** CandidatoDTO: un candidato en la búsqueda del CU25. */
export interface CandidatoDTO {
  /** Número de candidato. */
  legajo: number;
  /** Pueden venir null: verificarCuestionariosActivos devuelve solo el legajo. */
  nombre: string | null;
  apellido: string | null;
}

/** ClavesCandidatoDTO: un candidato con la clave que le generó la API (todavía sin guardar). */
export interface ClavesCandidatoDTO {
  apellido: string;
  nombre: string;
  tipoDocumento: string;
  nroDocumento: string;
  nroCandidato: number;
  claveAcceso: string;
}

/** SeleccionCandidatosRequest: para ver quién tiene un cuestionario activo y para generar las claves. */
export interface SeleccionCandidatosRequest {
  legajos: number[];
}

/** AltaEvaluacionRequest: para guardar la evaluación y para exportar las claves a Excel. */
export interface AltaEvaluacionRequest {
  codigoPuesto: number;
  /** ClaveCandidatoRequest tiene los mismos campos que ClavesCandidatoDTO. */
  claves: ClavesCandidatoDTO[];
}

//Opciones de respuesta

/** ItemOpcionDTO: un valor posible de la opción (por ejemplo "A VECES"). */
export interface ItemOpcionDTO {
  idItemOpcion: number;
  ordenVisualizacion: number;
  descripcion: string;
}

/** OpcionDeRespuestaDTO */
export interface OpcionDeRespuestaDTO {
  idOpcionDeRespuesta: number;
  nombre: string;
  descripcion: string | null;
  /** Ordenados por ordenVisualizacion. */
  items: ItemOpcionDTO[];
  /** Preguntas activas que la usan. */
  cantidadPreguntas: number;
  /** Si alguna pregunta usa sus ítems: no se pueden agregar, quitar ni reordenar. */
  estructuraBloqueada: boolean;
}

/** ItemOpcionRequest: idItemOpcion null en el alta; en la modificación, el id del ítem. */
export interface ItemOpcionRequest {
  idItemOpcion: number | null;
  descripcion: string;
}

/** OpcionDeRespuestaRequest: el orden de los ítems es el de la lista. En la modificación el nombre se ignora. */
export interface OpcionDeRespuestaRequest {
  nombre: string;
  descripcion: string | null;
  items: ItemOpcionRequest[];
}
