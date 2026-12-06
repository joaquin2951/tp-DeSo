import type { ErrorRespuesta } from "@/tipos/api";
import { cerrarSesion, leerSesion } from "@/lib/sesion";

const URL_BASE = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080").replace(/\/$/, "");

/** Error de la API */
export class ErrorDeApi extends Error {
  constructor(
    readonly estado: number,
    mensaje: string,
    readonly campos: Record<string, string> = {},
  ) {
    super(mensaje);
    this.name = "ErrorDeApi";
  }
}

type Metodo = "GET" | "POST" | "PUT" | "DELETE";

/** Un archivo que devolvió la API  */
export interface ArchivoDescargado {
  nombre: string;
  contenido: Blob;
}

/**
 * Hace el pedido y devuelve la respuesta si salió bien sino lanza ErrorDeApi
 */
async function enviar(metodo: Metodo, ruta: string, cuerpo: unknown, acepta: string): Promise<Response> {
  const sesion = leerSesion();
  const encabezados: Record<string, string> = { Accept: acepta };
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

  if (respuesta.ok) return respuesta;

  // Los errores de la API vienen siempre como ErrorRespuestaDTO
  const error = (await respuesta.json().catch(() => null)) as ErrorRespuesta | null;

  // Token vencido o inválido en un pedido autenticado hace que cierre la sesión.
  if (respuesta.status === 401 && sesion && !ruta.startsWith("/api/auth")) {
    cerrarSesion("expirada");
  }

  throw new ErrorDeApi(
    respuesta.status,
    error?.mensaje ?? `Error inesperado (${respuesta.status})`,
    error?.campos ?? {},
  );
}


async function pedir<T>(metodo: Metodo, ruta: string, cuerpo?: unknown): Promise<T> {
  const respuesta = await enviar(metodo, ruta, cuerpo, "application/json");
  if (respuesta.status === 204) return undefined as T; // sin contenido
  return (await respuesta.json()) as T;
}

async function descargar(metodo: Metodo, ruta: string, cuerpo?: unknown): Promise<ArchivoDescargado> {
  const respuesta = await enviar(metodo, ruta, cuerpo, "*/*");
  return {
    nombre: nombreDeArchivo(respuesta.headers.get("Content-Disposition")),
    contenido: await respuesta.blob(),
  };
}


export function nombreDeArchivo(contentDisposition: string | null): string {
  if (contentDisposition) {
    const codificado = /filename\*\s*=\s*(?:UTF-8|utf-8)''([^;]+)/.exec(contentDisposition);
    if (codificado) {
      try {
        return decodeURIComponent(codificado[1].trim().replace(/^"|"$/g, ""));
      } catch {
        
      }
    }
    const simple = /filename\s*=\s*"?([^";]+)"?/.exec(contentDisposition);
    if (simple) return simple[1].trim();
  }
  return "archivo";
}

export const api = {
  get: <T>(ruta: string) => pedir<T>("GET", ruta),
  post: <T>(ruta: string, cuerpo?: unknown) => pedir<T>("POST", ruta, cuerpo),
  put: <T>(ruta: string, cuerpo?: unknown) => pedir<T>("PUT", ruta, cuerpo),
  delete: <T = void>(ruta: string) => pedir<T>("DELETE", ruta),
  descargar,
};

/** Mensaje para mostrar para cualquier error */
export function mensajeDeError(error: unknown): string {
  if (error instanceof ErrorDeApi) return error.message;
  return "Ocurrió un error inesperado. Intente nuevamente.";
}
