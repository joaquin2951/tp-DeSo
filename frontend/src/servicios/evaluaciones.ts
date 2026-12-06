import { api, type ArchivoDescargado } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type {
  AltaEvaluacionRequest, CandidatoDTO, ClavesCandidatoDTO, CompetenciaDTO, PuestoDTO,
} from "@/tipos/api";

/** Endpoints de EvaluacionController (CU25 - Evaluar candidatos), en el orden de los pasos. */

const BASE = "/api/evaluaciones";

/** Candidatos activos. Filtros parciales; sin filtros, todos. */
export function buscarCandidatosParaEvaluar(
  filtros: { nombre?: string; apellido?: string; nroCandidato?: string } = {},
): Promise<CandidatoDTO[]> {
  return api.get<CandidatoDTO[]>(conConsulta(`${BASE}/candidatos`, filtros));
}

/** De los candidatos elegidos, los que ya tienen un cuestionario activo o en proceso (vacía = se puede seguir). */
export function candidatosConCuestionarioActivo(legajos: number[]): Promise<CandidatoDTO[]> {
  return api.post<CandidatoDTO[]>(`${BASE}/candidatos/con-cuestionario-activo`, { legajos });
}

/** Puestos activos para el desplegable de funciones. */
export function obtenerFunciones(): Promise<PuestoDTO[]> {
  return api.get<PuestoDTO[]>(`${BASE}/puestos`);
}

/** La función elegida, con sus competencias y puntajes mínimos. 404 si no existe o está dada de baja. */
export function seleccionarFuncion(codigo: number): Promise<PuestoDTO> {
  return api.get<PuestoDTO>(`${BASE}/puestos/${codigo}`);
}

/** Competencias de la función que no se pueden evaluar (vacía = se puede seguir). */
export function competenciasNoEvaluables(codigo: number): Promise<CompetenciaDTO[]> {
  return api.get<CompetenciaDTO[]>(`${BASE}/puestos/${codigo}/competencias-no-evaluables`);
}

/** Una clave para cada candidato. No guarda nada. */
export function generarClaves(legajos: number[]): Promise<ClavesCandidatoDTO[]> {
  return api.post<ClavesCandidatoDTO[]>(`${BASE}/claves`, { legajos });
}

/** Guarda la evaluación con un cuestionario ACTIVO por candidato (201). */
export function guardarEvaluacion(datos: AltaEvaluacionRequest): Promise<void> {
  return api.post<void>(BASE, datos);
}

/** El Excel (.xls) con los candidatos y sus claves. */
export function descargarExcelDeClaves(datos: AltaEvaluacionRequest): Promise<ArchivoDescargado> {
  return api.descargar("POST", `${BASE}/claves/excel`, datos);
}
