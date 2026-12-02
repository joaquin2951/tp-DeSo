import type { Rol } from "@/tipos/api";

/**
 * Todas las rutas del frontend en un solo lugar, para que nadie escriba una URL "a mano".
 * Si se agrega una pantalla, se agrega acá.
 */
export const RUTAS = {
  login: "/login",

  // Consultor
  inicioConsultor: "/consultor",
  puestos: "/consultor/puestos",
  competencias: "/consultor/competencias",
  factores: "/consultor/factores",
  preguntas: "/consultor/preguntas",
  opcionesDeRespuesta: "/consultor/opciones-de-respuesta",
  evaluarCandidatos: "/consultor/evaluaciones",
  ordenDeMerito: "/consultor/orden-de-merito",
  reporteComparativo: "/consultor/reportes",
  importarCandidatos: "/consultor/candidatos/importar",

  // Candidato (CU26)
  cuestionario: "/cuestionario",
} as const;

/** Pantalla a la que va cada rol después de iniciar sesión. */
export function rutaDeInicio(rol: Rol): string {
  return rol === "CONSULTOR" ? RUTAS.inicioConsultor : RUTAS.cuestionario;
}
