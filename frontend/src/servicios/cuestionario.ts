import { api } from "@/lib/api";
import type {
  BloqueCuestionarioDTO,
  CuestionarioDTO,
  RespuestaRequest,
  ResultadoGuardadoBloqueDTO,
} from "@/tipos/api";

/**
 * Endpoints de CuestionarioController. Ninguno recibe el id del cuestionario: sale del token del candidato.
 * Errores: 409 si el cuestionario ya terminó o se le acabó el tiempo; 404 si no existe el bloque.
 */

/** Ingreso a las instrucciones */
export function ingresarAlCuestionario(): Promise<CuestionarioDTO> {
  return api.post<CuestionarioDTO>("/api/cuestionario/ingreso");
}

/** Comienza o retoma */
export async function iniciarCuestionario(): Promise<BloqueCuestionarioDTO | null> {
  return (await api.post<BloqueCuestionarioDTO | undefined>("/api/cuestionario/inicio")) ?? null;
}

/** Guarda las respuestas del bloque */
export function responderBloque(nroBloque: number, respuestas: RespuestaRequest[]): Promise<ResultadoGuardadoBloqueDTO> {
  return api.post<ResultadoGuardadoBloqueDTO>(`/api/cuestionario/bloques/${nroBloque}/respuestas`, { respuestas });
}

/** Cierra el cuestionario: COMPLETO si respondió todos los bloques sino INCOMPLETO. */
export function finalizarCuestionario(): Promise<void> {
  return api.post<void>("/api/cuestionario/finalizacion");
}
