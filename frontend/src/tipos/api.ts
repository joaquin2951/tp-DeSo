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
