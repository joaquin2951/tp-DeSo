import { api } from "@/lib/api";
import { guardarSesion, type Sesion } from "@/lib/sesion";
import type { LoginCandidatoRequest, LoginConsultorRequest, LoginResponse } from "@/tipos/api";

/**
 * Login (CU01). Si la API acepta los datos, guarda la sesión y la devuelve.
 * Si no, lanza ErrorDeApi: 401 credenciales inválidas, 403 límite de accesos (candidato), 400 validación.
 */
export async function iniciarSesionConsultor(datos: LoginConsultorRequest): Promise<Sesion> {
  const sesion = await api.post<LoginResponse>("/api/auth/consultor", datos);
  guardarSesion(sesion);
  return sesion;
}

export async function iniciarSesionCandidato(datos: LoginCandidatoRequest): Promise<Sesion> {
  const sesion = await api.post<LoginResponse>("/api/auth/candidato", datos);
  guardarSesion(sesion);
  return sesion;
}
