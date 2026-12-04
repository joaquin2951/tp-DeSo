/** TipoDeLogueo */
export type Rol = "CONSULTOR" | "CANDIDATO";

/** ErrorRespuestaDTO */
export interface ErrorRespuesta {
  estado: number;
  error: string;
  mensaje: string;
  ruta: string;
  fechaHora: string;
  /** Errores por campo cuando falla la validación (@Valid). Vacío en otro caso. */
  campos: Record<string, string>;
}

// Autenticaciom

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
  expiraEn: string;
}

// Competencias
export type TipoCompetencia = "TECNICA" | "ACTITUDINAL";

/** CompetenciaDTO */
export interface CompetenciaDTO {
  codigo: number;
  nombre: string;
  descripcion: string | null;
  tipo: TipoCompetencia | null;
}

// Puestos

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

/** Filtros GET /api/puestos */
export interface FiltrosPuesto {
  codigo?: string;
  nombre?: string;
  empresa?: string;
}
