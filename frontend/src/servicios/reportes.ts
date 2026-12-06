import { api, type ArchivoDescargado } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { CandidatoEvaluadoDTO, FuncionEvaluadaDTO, ReporteComparativoDTO } from "@/tipos/api";

/** Endpoints de ReporteController */

const BASE = "/api/reportes/comparativo";

/** Puestos con al menos un candidato con el cuestionario completo */
export function buscarFuncionesEvaluadas(filtros: { nombre?: string; empresa?: string } = {}): Promise<FuncionEvaluadaDTO[]> {
  return api.get<FuncionEvaluadaDTO[]>(conConsulta(`${BASE}/funciones`, filtros));
}

/** Candidatos con el cuestionario completo para la función. */
export function buscarCandidatosEvaluados(codigoFuncion: number): Promise<CandidatoEvaluadoDTO[]> {
  return api.get<CandidatoEvaluadoDTO[]>(`${BASE}/funciones/${codigoFuncion}/candidatos`);
}

/** El reporte, para mostrarlo en pantalla. 400 si el cuestionario no está completo, 404 si no existe. */
export function obtenerReporteComparativo(idCuestionario: number): Promise<ReporteComparativoDTO> {
  return api.get<ReporteComparativoDTO>(`${BASE}/${idCuestionario}`);
}

/** El mismo reporte como página HTML imprimible. */
export function descargarReporteComparativo(idCuestionario: number): Promise<ArchivoDescargado> {
  return api.descargar("GET", `${BASE}/${idCuestionario}/archivo`);
}
