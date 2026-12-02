import { useSyncExternalStore } from "react";
import type { LoginResponse } from "@/tipos/api";

/**
 * Sesión del usuario: es el LoginResponse que devuelve la API, guardado en localStorage.
 *
 * Se lee con el hook useSesion(), que devuelve:
 *   - undefined: todavía no se sabe (primer render, en el servidor no existe localStorage)
 *   - null:      no hay sesión, o el token ya venció
 *   - la sesión: hay un usuario logueado
 *
 * Por qué useSyncExternalStore y no useState + useEffect: localStorage es un "almacén externo" a React.
 * Este hook es la forma que da React para leerlo sin errores de hidratación, y se entera de los cambios
 * (por ejemplo, si se cierra la sesión en otra pestaña).
 */
export type Sesion = LoginResponse;

/** Por qué se cerró la sesión. Lo usa la pantalla de login para mostrar un aviso. */
export type MotivoDeCierre = "expirada";

const CLAVE = "capitalhumano.sesion";
const oyentes = new Set<() => void>();

// useSyncExternalStore exige devolver el mismo objeto si nada cambió: se guarda el último leído
let ultimoTexto: string | null = null;
let ultimaSesion: Sesion | null = null;
let motivoPendiente: MotivoDeCierre | null = null;

function avisarCambio() {
  oyentes.forEach((oyente) => oyente());
}

function vencida(sesion: Sesion): boolean {
  return new Date(sesion.expiraEn).getTime() <= Date.now();
}

/** Lee la sesión guardada. Devuelve null si no hay o si el token venció. */
export function leerSesion(): Sesion | null {
  if (typeof window === "undefined") return null;
  const texto = window.localStorage.getItem(CLAVE);
  if (texto !== ultimoTexto) {
    ultimoTexto = texto;
    try {
      ultimaSesion = texto ? (JSON.parse(texto) as Sesion) : null;
    } catch {
      ultimaSesion = null; // dato corrupto: se trata como si no hubiera sesión
    }
  }
  return ultimaSesion && !vencida(ultimaSesion) ? ultimaSesion : null;
}

export function guardarSesion(sesion: Sesion) {
  window.localStorage.setItem(CLAVE, JSON.stringify(sesion));
  motivoPendiente = null;
  avisarCambio();
}

/** Cierra la sesión. Con motivo, la pantalla de login lo informa (por ejemplo, "su sesión expiró"). */
export function cerrarSesion(motivo?: MotivoDeCierre) {
  window.localStorage.removeItem(CLAVE);
  motivoPendiente = motivo ?? null;
  avisarCambio();
}

/** Devuelve el motivo del último cierre y lo borra (se informa una sola vez). */
export function consumirMotivoDeCierre(): MotivoDeCierre | null {
  const motivo = motivoPendiente;
  motivoPendiente = null;
  return motivo;
}

function suscribirse(oyente: () => void) {
  oyentes.add(oyente);
  // "storage" se dispara cuando otra pestaña cambia el localStorage
  const alCambiarEnOtraPestania = (e: StorageEvent) => {
    if (e.key === CLAVE) oyente();
  };
  window.addEventListener("storage", alCambiarEnOtraPestania);
  return () => {
    oyentes.delete(oyente);
    window.removeEventListener("storage", alCambiarEnOtraPestania);
  };
}

/** Hook para leer la sesión desde cualquier componente cliente. */
export function useSesion(): Sesion | null | undefined {
  return useSyncExternalStore(suscribirse, leerSesion, () => undefined);
}

/** Iniciales para el avatar del encabezado: "Joaquín Hernández" -> "JH". */
export function iniciales(sesion: Sesion): string {
  return `${sesion.nombre.charAt(0)}${sesion.apellido.charAt(0)}`.toUpperCase();
}
