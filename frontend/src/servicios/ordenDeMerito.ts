import { api, type ArchivoDescargado } from "@/lib/api";
import { conConsulta } from "@/lib/consulta";
import type { EvaluacionDTO, OrdenDeMeritoDTO, OrdenDeMeritoRequest, PuestoOrdenMeritoDTO } from "@/tipos/api";

/** Endpoints de OrdenDeMeritoController (CU28 - Emitir orden de mérito). */

const BASE = "/api/orden-de-merito";

/** Puestos con sus candidatos y evaluaciones completas. Filtros parciales; incluye puestos sin evaluaciones. */
export function buscarPuestosParaOrdenDeMerito(
  filtros: { codigo?: string; nombre?: string; empresa?: string } = {},
): Promise<PuestoOrdenMeritoDTO[]> {
  return api.get<PuestoOrdenMeritoDTO[]>(conConsulta(`${BASE}/puestos`, filtros));
}

/** Evaluaciones del puesto. 404 si el puesto no existe. */
export function obtenerEvaluacionesDelPuesto(codigoPuesto: number): Promise<EvaluacionDTO[]> {
  return api.get<EvaluacionDTO[]>(`${BASE}/puestos/${codigoPuesto}/evaluaciones`);
}

/** El ranking, para mostrarlo en pantalla. 400 sin evaluaciones o con una de otro puesto, 404 si algo no existe. */
export function generarOrdenDeMerito(datos: OrdenDeMeritoRequest): Promise<OrdenDeMeritoDTO> {
  return api.post<OrdenDeMeritoDTO>(BASE, datos);
}

/** El mismo ranking como página HTML imprimible (el servidor lo vuelve a calcular a partir de los ids). */
export function descargarOrdenDeMerito(datos: OrdenDeMeritoRequest): Promise<ArchivoDescargado> {
  return api.descargar("POST", `${BASE}/imprimible`, datos);
}
