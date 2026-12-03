import type { ErrorRespuesta } from "@/tipos/api";
import { cerrarSesion, leerSesion } from "@/lib/sesion";

/**
 * Cliente de la API. TODOS los pedidos al backend pasan por acá, así que esto resuelve en un solo lugar:
 *   - la URL base,
 *   - el encabezado Authorization: Bearer <token>,
 *   - los errores: si la respuesta no es 2xx, lanza ErrorDeApi con el mensaje del backend,
 *   - el 401: si el token venció, cierra la sesión (la pantalla protegida manda al login).
 *
 * Uso:
 *   const puestos = await api.get<PuestoDTO[]>("/api/puestos");
 *   await api.post<PuestoDTO>("/api/puestos", datos);
 *   try { ... } catch (e) { if (e instanceof ErrorDeApi) mostrar(e.message, e.campos) }
 */

const URL_BASE = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080").replace(/\/$/, "");

/** Error de la API, con el mensaje para el usuario y los errores por campo. */
export class ErrorDeApi extends Error {
  constructor(
    /** Código HTTP. 0 si no se pudo conectar con el servidor. */
    readonly estado: number,
    mensaje: string,
    /** Errores por campo de la validación (@Valid): { nombreDelCampo: "mensaje" }. */
    readonly campos: Record<string, string> = {},
  ) {
    super(mensaje);
    this.name = "ErrorDeApi";
  }
}

type Metodo = "GET" | "POST" | "PUT" | "DELETE";

async function pedir<T>(metodo: Metodo, ruta: string, cuerpo?: unknown): Promise<T> {
  const sesion = leerSesion();
  const encabezados: Record<string, string> = { Accept: "application/json" };
  if (sesion) encabezados.Authorization = `Bearer ${sesion.token}`;

  let body: BodyInit | undefined;
  if (cuerpo instanceof FormData) {
    body = cuerpo; // archivos: el navegador arma el Content-Type multipart
  } else if (cuerpo !== undefined) {
    encabezados["Content-Type"] = "application/json";
    body = JSON.stringify(cuerpo);
  }

  let respuesta: Response;
  try {
    respuesta = await fetch(`${URL_BASE}${ruta}`, { method: metodo, headers: encabezados, body });
  } catch {
    throw new ErrorDeApi(0, "No se pudo conectar con el servidor. Verifique que la API esté en funcionamiento.");
  }

  if (respuesta.ok) {
    if (respuesta.status === 204) return undefined as T; // sin contenido
    return (await respuesta.json()) as T;
  }

  // Los errores de la API vienen siempre como ErrorRespuestaDTO (ManejadorGlobalDeExcepciones)
  const error = (await respuesta.json().catch(() => null)) as ErrorRespuesta | null;

  // Token vencido o inválido en un pedido autenticado: se cierra la sesión.
  // En los logins (/api/auth) el 401 significa "credenciales inválidas" y no se toca nada.
  if (respuesta.status === 401 && sesion && !ruta.startsWith("/api/auth")) {
    cerrarSesion("expirada");
  }

  throw new ErrorDeApi(
    respuesta.status,
    error?.mensaje ?? `Error inesperado (${respuesta.status})`,
    error?.campos ?? {},
  );
}

export const api = {
  get: <T>(ruta: string) => pedir<T>("GET", ruta),
  post: <T>(ruta: string, cuerpo?: unknown) => pedir<T>("POST", ruta, cuerpo),
  put: <T>(ruta: string, cuerpo?: unknown) => pedir<T>("PUT", ruta, cuerpo),
  delete: <T = void>(ruta: string) => pedir<T>("DELETE", ruta),
};

/** Mensaje para mostrar a partir de cualquier error atrapado en un catch. */
export function mensajeDeError(error: unknown): string {
  if (error instanceof ErrorDeApi) return error.message;
  return "Ocurrió un error inesperado. Intente nuevamente.";
}
