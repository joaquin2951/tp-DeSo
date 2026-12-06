import type { ErrorRespuesta } from "@/tipos/api";
import { cerrarSesion, leerSesion } from "@/lib/sesion";

const URL_BASE = (process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080").replace(/\/$/, "");

/** Error de la API, con el mensaje para el usuario y los errores por campo */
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

/** Un archivo que devolvió la API */
export interface ArchivoDescargado {
  /** Nombre que sugiere la API en Content-Disposition. */
  nombre: string;
  contenido: Blob;
}

/**
 * Hace el pedido y devuelve la respuesta si salió bien (2xx). Si no, lanza ErrorDeApi
 * Lo usan tanto los pedidos que esperan JSON como las descargas de archivos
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

  const error = (await respuesta.json().catch(() => null)) as ErrorRespuesta | null;

  // Token vencido o inválido en un pedido autenticado: se cierra la sesión
  // En los logins (/api/auth) el 401 significa "credenciales inválidas"
  if (respuesta.status === 401 && sesion && !ruta.startsWith("/api/auth")) {
    cerrarSesion("expirada");
  }

  throw new ErrorDeApi(
    respuesta.status,
    error?.mensaje ?? `Error inesperado (${respuesta.status})`,
    error?.campos ?? {},
  );
}

/** Pedido que espera JSON (o nada, si la API responde sin cuerpo). */
async function pedir<T>(metodo: Metodo, ruta: string, cuerpo?: unknown): Promise<T> {
  const respuesta = await enviar(metodo, ruta, cuerpo, "application/json");
  // Sin cuerpo: 204, o un 201 de ResponseEntity.status(CREATED).build() (como POST /api/evaluaciones)
  const texto = respuesta.status === 204 ? "" : await respuesta.text();
  return (texto ? JSON.parse(texto) : undefined) as T;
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
        // si viene mal codificado, se prueba con filename=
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

/** Mensaje para mostrar a partir de cualquier error atrapado en un catch. */
export function mensajeDeError(error: unknown): string {
  if (error instanceof ErrorDeApi) return error.message;
  return "Ocurrió un error inesperado. Intente nuevamente.";
}
