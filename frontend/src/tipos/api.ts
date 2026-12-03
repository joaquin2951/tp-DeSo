/**
 * Tipos de los datos que se intercambian con la API. Copian los DTO del backend
 * (paquete com.prueba.pruebatp.DTO): si cambia un DTO, hay que cambiarlo acá también.
 */

/** TipoDeLogueo del backend. */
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

// ---- Autenticación (CU01) ----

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

/** LoginResponse: lo devuelven los dos logins y es lo que se guarda como sesión. */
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
